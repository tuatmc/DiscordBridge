package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.net.WebSocketEvents;
import dev.sugawa.discordnotify.net.WebSocketLink;
import dev.sugawa.discordnotify.util.Json;
import java.io.EOFException;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** One WebSocket. Reports nothing after it was closed. Everything but the events runs on the gateway thread. */
final class GatewayConnection implements WebSocketEvents {
    /** Stands for a loss without a close code. */
    static final int NO_CLOSE_CODE = 1006;

    private static final Logger LOGGER = LogManager.getLogger(GatewayConnection.class);
    private static final String QUERY = "/?v=10&encoding=json";
    private static final Duration CLOSE_TIMEOUT = Duration.ofSeconds(5);

    private final GatewayThread thread;
    private final Handler handler;
    private WebSocketLink socket;
    private boolean closed;

    /** Receives what happens on the connection, on the gateway thread. */
    interface Handler {
        /** A payload arrived. */
        void onPayload(JsonObject payload);

        /** The connection failed or was lost. */
        void onLost(int code, String reason);
    }

    /** Does not connect yet. */
    GatewayConnection(GatewayThread thread, Handler handler) {
        this.thread = thread;
        this.handler = handler;
    }

    /** Starts to connect. timeout covers everything until the WebSocket is open. */
    void open(Transport transport, CompletableFuture<URI> address, Duration timeout) {
        address.thenAccept(url -> transport.connect(withQuery(url), timeout, this))
                .whenComplete((started, error) -> reportFailure(error));
    }

    /** Sends a payload. Does nothing without a connection. */
    void send(JsonObject payload) {
        if (!closed && socket != null) {
            socket.send(payload.toString());
        }
    }

    /** Closes, and aborts if the peer does not answer. */
    void close(int code) {
        if (closed) {
            return;
        }
        closed = true;
        if (socket != null) {
            socket.close(code);
            thread.schedule(socket::abort, CLOSE_TIMEOUT);
        }
    }

    @Override
    public void onOpen(WebSocketLink opened) {
        thread.run(() -> {
            if (closed) {
                opened.abort();
                return;
            }
            socket = opened;
        });
    }

    @Override
    public void onText(String text) {
        thread.run(() -> receive(text));
    }

    @Override
    public void onClose(int code, String reason) {
        thread.run(() -> lose(code, reason));
    }

    @Override
    public void onError(Throwable error) {
        reportFailure(error);
    }

    private void receive(String text) {
        if (closed) {
            return;
        }
        try {
            handler.onPayload(Json.parse(text).getAsJsonObject());
        } catch (RuntimeException error) {
            LOGGER.error("Failed to handle a payload from Discord", error);
            lose(NO_CLOSE_CODE, "unexpected payload");
        }
    }

    private void reportFailure(Throwable error) {
        if (error != null) {
            thread.run(() -> lose(NO_CLOSE_CODE, describe(rootCause(error))));
        }
    }

    /** Empty if the peer just cut the connection. */
    private static String describe(Throwable cause) {
        return cause instanceof EOFException && cause.getMessage() == null ? "" : cause.toString();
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
