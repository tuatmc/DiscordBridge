package dev.sugawa.discordnotify.net;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** Keeps the events of a WebSocket for the test. */
final class RecordingEvents implements WebSocketEvents {
    static final String OPEN = "open";
    static final String ERROR = "error";

    private final BlockingQueue<String> events = new LinkedBlockingQueue<>();
    private volatile WebSocketLink link;

    @Override
    public void onOpen(WebSocketLink opened) {
        link = opened;
        events.add(OPEN);
    }

    @Override
    public void onText(String text) {
        events.add("text " + text);
    }

    @Override
    public void onClose(int code, String reason) {
        events.add("close " + code + " " + reason);
    }

    @Override
    public void onError(Throwable error) {
        events.add(ERROR);
    }

    WebSocketLink link() {
        return link;
    }

    /** Waits for the next event. */
    String next() throws InterruptedException {
        String event = events.poll(10, TimeUnit.SECONDS);
        if (event == null) {
            throw new AssertionError("No event");
        }
        return event;
    }

    boolean staysQuiet() throws InterruptedException {
        return events.poll(200, TimeUnit.MILLISECONDS) == null;
    }
}
