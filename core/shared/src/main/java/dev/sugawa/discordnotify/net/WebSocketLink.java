package dev.sugawa.discordnotify.net;

/** An open WebSocket. Failures go to WebSocketEvents. */
public interface WebSocketLink {
    /** Sends a text. Never blocks, and keeps the order. */
    void send(String text);

    /** Starts to close. Never blocks. */
    void close(int code);

    /** Cuts the connection at once. */
    void abort();
}
