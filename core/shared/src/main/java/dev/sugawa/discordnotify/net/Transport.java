package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

/** HTTP and WebSocket connections. */
public interface Transport {
    /** Waits until the whole reply is read. The timeout covers everything; when it passes, SocketTimeoutException. */
    HttpReply exchange(HttpCall call, Duration timeout) throws IOException, InterruptedException;

    /** Starts to open a WebSocket and returns at once. The timeout covers everything until it is open. */
    void connect(URI url, Duration timeout, WebSocketEvents events);
}
