package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1本のWebSocket. 閉じた後は何も知らせない. 受け取り以外はGatewayのスレッドから使う. */
final class GatewayConnection implements WebSocket.Listener {
    /** 切断コードが無い切断. */
    static final int NO_CLOSE_CODE = 1006;

    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayConnection.class);
    private static final String QUERY = "/?v=10&encoding=json";
    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(5);

    private final GatewayThread thread;
    private final Handler handler;
    private final StringBuilder fragments = new StringBuilder();
    private CompletableFuture<WebSocket> sending;
    private WebSocket socket;
    private boolean closed;

    /** 接続の出来事の受け取り手. Gatewayのスレッドから呼ぶ. */
    interface Handler {
        /** 内容を受けた. */
        void onPayload(JsonObject payload);

        /** つながらなかったか, 切れた. */
        void onLost(int code, String reason);
    }

    /** まだ接続しない. */
    GatewayConnection(GatewayThread thread, Handler handler) {
        this.thread = thread;
        this.handler = handler;
    }

    /** 接続を始める. timeoutはWebSocketがつながるまでの上限. */
    void open(HttpClient http, CompletableFuture<URI> address, Duration timeout) {
        address.thenCompose(url ->
                        http.newWebSocketBuilder().connectTimeout(timeout).buildAsync(withQuery(url), this))
                .whenComplete((opened, error) -> reportFailure(error));
    }

    /** 前の送信が終わってから送る. */
    void send(JsonObject payload) {
        if (closed || socket == null) {
            return;
        }
        String text = payload.toString();
        sending = sending.thenCompose(ready -> ready.sendText(text, true));
        sending.whenComplete((sent, error) -> reportFailure(error));
    }

    /** 閉じる. 相手が応じなければ打ち切る. */
    void close(int code) {
        if (closed) {
            return;
        }
        closed = true;
        if (socket != null) {
            socket.sendClose(code, "");
            thread.schedule(socket::abort, CLOSE_TIMEOUT);
        }
    }

    @Override
    public void onOpen(WebSocket opened) {
        thread.run(() -> {
            if (closed) {
                opened.abort();
                return;
            }
            socket = opened;
            sending = CompletableFuture.completedFuture(opened);
            opened.request(1);
        });
    }

    @Override
    public CompletionStage<?> onText(WebSocket source, CharSequence data, boolean last) {
        fragments.append(data);
        if (last) {
            String text = fragments.toString();
            fragments.setLength(0);
            fragments.trimToSize();
            thread.run(() -> receive(text));
        }
        source.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket source, int code, String reason) {
        thread.run(() -> lose(code, reason));
        return null;
    }

    @Override
    public void onError(WebSocket source, Throwable error) {
        reportFailure(error);
    }

    private void receive(String text) {
        if (closed) {
            return;
        }
        try {
            handler.onPayload(JsonParser.parseString(text).getAsJsonObject());
        } catch (RuntimeException error) {
            LOGGER.error("Failed to handle a payload from Discord", error);
            lose(NO_CLOSE_CODE, "unexpected payload");
        }
    }

    private void reportFailure(Throwable error) {
        if (error != null) {
            thread.run(() -> lose(NO_CLOSE_CODE, rootCause(error).toString()));
        }
    }

    private static Throwable rootCause(Throwable error) {
        return error.getCause() == null ? error : rootCause(error.getCause());
    }

    private void lose(int code, String reason) {
        if (!closed) {
            handler.onLost(code, reason);
        }
    }

    private static URI withQuery(URI url) {
        String base = url.toString();
        return URI.create((base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + QUERY);
    }
}
