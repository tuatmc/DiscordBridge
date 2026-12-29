package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.util.Immutable;
import dev.sugawa.discordnotify.util.Texts;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The connection for one token. Resumes or reconnects after each loss until it is ended. */
final class GatewaySession implements GatewayConnection.Handler {
    private static final Logger LOGGER = LogManager.getLogger(GatewaySession.class);
    private static final int NORMAL_CLOSE = 1000;
    private static final int RESUMABLE_CLOSE = 4000;
    private static final String CONNECTION_LOST = "connection lost";
    /** Not authenticated, invalid sequence, timed out. Each needs a new session. */
    private static final Set<Integer> SESSION_LOST_CODES = Immutable.set(4003, 4007, 4009);

    private final Transport transport;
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

    /** Does not connect yet. */
    GatewaySession(
            Transport transport,
            GatewayAddress address,
            GatewayThread thread,
            GatewayTimings timings,
            GatewayListener listener,
            String botToken) {
        this.transport = transport;
        this.address = address;
        this.thread = thread;
        this.timings = timings;
        this.listener = listener;
        this.botToken = botToken;
        this.heartbeat = new Heartbeat(thread, this::sendHeartbeat, () -> reconnect("no heartbeat ACK"));
        this.backoff = new Backoff(timings);
    }

    /** Starts to connect. Does not wait. */
    void start() {
        thread.run(this::open);
    }

    /** Ends the session. Does not wait. Later events are dropped. */
    void end() {
        ended = true;
        thread.run(() -> release(NORMAL_CLOSE));
    }

    /** Is this session still active for the token? */
    boolean isActiveWith(String token) {
        return !ended && botToken.equals(token);
    }

    /** The names. */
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
            case GatewayPayloads.DISPATCH:
                dispatch(payload.get("t").getAsString(), JsonFields.object(payload, "d"));
                break;
            case GatewayPayloads.HEARTBEAT:
                sendHeartbeat();
                break;
            case GatewayPayloads.RECONNECT:
                reconnect("Discord asked to reconnect");
                break;
            case GatewayPayloads.INVALID_SESSION:
                restart(JsonFields.flag(payload, "d"));
                break;
            case GatewayPayloads.HELLO:
                greet(payload.getAsJsonObject("d"));
                break;
            case GatewayPayloads.HEARTBEAT_ACK:
                heartbeat.acknowledge();
                break;
            default:
                break;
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

    /** The reason to log for a loss. Only the code if there is no reason. */
    static String describeLoss(int code, String reason) {
        boolean hasReason = !Texts.isBlank(reason);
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
        connection.open(transport, chooseUrl(), timings.openTimeout());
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
            case "READY":
                state.begin(data);
                markReady();
                break;
            case "RESUMED":
                markReady();
                break;
            default:
                break;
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
        LOGGER.warn("{} ({}). Reconnecting in {} s", event, reason, delay.getSeconds());
        timer = thread.schedule(this::open, delay);
    }

    /** Alternates between the resume URL and the normal URL. */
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
