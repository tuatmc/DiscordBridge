package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1つのトークンでの接続. 終わるまで, 切れるたびに再開か接続し直しをする. */
final class GatewaySession implements GatewayConnection.Handler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GatewaySession.class);
    private static final int NORMAL_CLOSE = 1000;
    private static final int RESUMABLE_CLOSE = 4000;
    private static final String CONNECTION_LOST = "connection lost";
    /** 未認証, 番号の誤り, 時間切れ. どれも新しいセッションが要る. */
    private static final Set<Integer> SESSION_LOST_CODES = Set.of(4003, 4007, 4009);

    private final HttpClient http;
    private final GatewayAddress address;
    private final GatewayThread thread;
    private final GatewayTimings timings;
    private final GatewayListener listener;
    private final String botToken;
    private final NameTable names = new NameTable();
    private final ResumeState state = new ResumeState();
    private final Heartbeat heartbeat;
    private final Backoff backoff;
    private volatile boolean ended;
    private GatewayConnection connection;
    private Future<?> timer;
    private boolean greeted;
    private boolean usingResumeUrl;
    private boolean resumeUrlFailed;
    private Long readyAt;

    /** まだ接続しない. */
    GatewaySession(
            HttpClient http,
            GatewayAddress address,
            GatewayThread thread,
            GatewayTimings timings,
            GatewayListener listener,
            String botToken) {
        this.http = http;
        this.address = address;
        this.thread = thread;
        this.timings = timings;
        this.listener = listener;
        this.botToken = botToken;
        this.heartbeat = new Heartbeat(thread, this::sendHeartbeat, () -> reconnect("no heartbeat ACK"));
        this.backoff = new Backoff(timings);
    }

    /** 接続を始める. 待たない. */
    void start() {
        thread.run(this::open);
    }

    /** 終わらせる. 待たない. 以後のイベントは捨てる. */
    void end() {
        ended = true;
        thread.run(() -> release(NORMAL_CLOSE));
    }

    /** このトークンの接続を続けているか. */
    boolean isActiveWith(String token) {
        return !ended && botToken.equals(token);
    }

    /** 名前の表. */
    DiscordNames names() {
        return names;
    }

    @Override
    public void onPayload(JsonObject payload) {
        if (ended) {
            return;
        }
        state.track(payload);
        switch (payload.get("op").getAsInt()) {
            case GatewayPayloads.DISPATCH -> dispatch(payload.get("t").getAsString(), JsonFields.object(payload, "d"));
            case GatewayPayloads.HEARTBEAT -> sendHeartbeat();
            case GatewayPayloads.RECONNECT -> reconnect("Discord asked to reconnect");
            case GatewayPayloads.INVALID_SESSION -> restart(JsonFields.flag(payload, "d"));
            case GatewayPayloads.HELLO -> greet(payload.getAsJsonObject("d"));
            case GatewayPayloads.HEARTBEAT_ACK -> heartbeat.acknowledge();
            default -> {}
        }
    }

    @Override
    public void onLost(int code, String reason) {
        if (ended) {
            return;
        }
        Optional<FatalClose> fatal = FatalClose.of(code);
        if (fatal.isPresent()) {
            ended = true;
            release(NORMAL_CLOSE);
            LOGGER.error(fatal.get().message());
            return;
        }
        if (SESSION_LOST_CODES.contains(code)) {
            state.forget();
        }
        reconnect(describeLoss(code, reason));
    }

    /** 切断のログに書く理由. 理由が無ければ切断コードだけにする. */
    static String describeLoss(int code, String reason) {
        boolean hasReason = !reason.isBlank();
        if (code == GatewayConnection.NO_CLOSE_CODE) {
            return hasReason ? reason : CONNECTION_LOST;
        }
        return hasReason ? "code " + code + " " + reason : "code " + code;
    }

    private void open() {
        if (ended) {
            return;
        }
        greeted = false;
        readyAt = null;
        connection = new GatewayConnection(thread, this);
        timer = thread.schedule(() -> reconnect("timed out"), timings.openTimeout());
        connection.open(http, chooseUrl(), timings.openTimeout());
    }

    private CompletableFuture<URI> chooseUrl() {
        Optional<URI> resumeUrl = state.resumeUrl().filter(url -> !resumeUrlFailed);
        usingResumeUrl = resumeUrl.isPresent();
        return resumeUrl.map(CompletableFuture::completedFuture).orElseGet(address::find);
    }

    private void greet(JsonObject hello) {
        greeted = true;
        resumeUrlFailed = false;
        timer.cancel(false);
        heartbeat.start(Duration.ofMillis(hello.get("heartbeat_interval").getAsLong()));
        connection.send(state.greeting(botToken));
    }

    private void dispatch(String event, JsonObject data) {
        switch (event) {
            case "READY" -> {
                state.begin(data);
                markReady();
            }
            case "RESUMED" -> markReady();
            default -> {}
        }
        try {
            names.apply(event, data);
            if (event.equals("MESSAGE_CREATE")) {
                listener.onMessageCreate(data, state.selfUserId());
            }
        } catch (RuntimeException error) {
            LOGGER.error("Failed to handle {} from Discord", event, error);
        }
    }

    private void markReady() {
        readyAt = System.nanoTime();
        LOGGER.info("Connected to Discord");
    }

    private void sendHeartbeat() {
        connection.send(state.heartbeat());
    }

    private void restart(boolean resumable) {
        if (!resumable) {
            state.forget();
        }
        reconnect("invalid session");
    }

    private void reconnect(String reason) {
        if (ended) {
            return;
        }
        release(RESUMABLE_CLOSE);
        if (!greeted) {
            avoidFailedUrl();
        }
        Duration delay = backoff.next(connectedFor());
        String event = greeted ? "Disconnected from Discord" : "Cannot connect to Discord";
        LOGGER.warn("{} ({}). Reconnecting in {} s", event, reason, delay.toSeconds());
        timer = thread.schedule(this::open, delay);
    }

    /** 再開用のURLと普段のURLを交互に試す. */
    private void avoidFailedUrl() {
        resumeUrlFailed = usingResumeUrl;
        if (!usingResumeUrl) {
            address.forget();
        }
    }

    private Duration connectedFor() {
        return readyAt == null ? Duration.ZERO : Duration.ofNanos(System.nanoTime() - readyAt);
    }

    private void release(int closeCode) {
        heartbeat.stop();
        if (timer != null) {
            timer.cancel(false);
        }
        if (connection != null) {
            connection.close(closeCode);
        }
    }
}
