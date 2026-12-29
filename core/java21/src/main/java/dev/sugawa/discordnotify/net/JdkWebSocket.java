package dev.sugawa.discordnotify.net;

import java.io.EOFException;
import java.net.http.WebSocket;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** A WebSocket of java.net.http. */
final class JdkWebSocket implements WebSocket.Listener, WebSocketLink {
    /** What java.net.http reports if the connection ends without a close frame. */
    private static final int CLOSED_ABNORMALLY = 1006;

    private final WebSocketEvents events;
    private final StringBuilder fragments = new StringBuilder();
    private final Object delivery = new Object();
    private CompletableFuture<WebSocket> sending;
    private WebSocket socket;
    private volatile boolean finished;

    /** Takes who receives the events. */
    JdkWebSocket(WebSocketEvents events) {
        this.events = events;
    }

    /** Sends after the previous text, because java.net.http takes only one at a time. */
    @Override
    public synchronized void send(String text) {
        sending = sending.thenCompose(ready -> ready.sendText(text, true));
        sending.whenComplete((sent, error) -> failIfPresent(error));
    }

    @Override
    public void close(int code) {
        socket.sendClose(code, "").whenComplete((sent, error) -> failIfPresent(error));
    }

    @Override
    public void abort() {
        finished = true;
        socket.abort();
    }

    @Override
    public void onOpen(WebSocket opened) {
        socket = opened;
        sending = CompletableFuture.completedFuture(opened);
        events.onOpen(this);
        opened.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket source, CharSequence data, boolean last) {
        fragments.append(data);
        if (last) {
            String text = fragments.toString();
            fragments.setLength(0);
            fragments.trimToSize();
            deliver(() -> events.onText(text));
        }
        source.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket source, int code, String reason) {
        if (code == CLOSED_ABNORMALLY) {
            failIfPresent(new EOFException());
        } else {
            finish(() -> events.onClose(code, reason));
        }
        return null;
    }

    @Override
    public void onError(WebSocket source, Throwable error) {
        failIfPresent(error);
    }

    /** Reports the first failure, unless the WebSocket was already finished. */
    void failIfPresent(Throwable error) {
        if (error != null) {
            finish(() -> events.onError(error));
        }
    }

    private void finish(Runnable lastEvent) {
        deliver(() -> {
            finished = true;
            lastEvent.run();
        });
    }

    /** Failures of send can come from another thread than the other events. */
    private void deliver(Runnable event) {
        synchronized (delivery) {
            if (!finished) {
                event.run();
            }
        }
    }
}
