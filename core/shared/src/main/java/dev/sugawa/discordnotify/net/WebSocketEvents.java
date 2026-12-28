package dev.sugawa.discordnotify.net;

/** Receives what happens on a WebSocket. Called one after another; onClose or onError is the last call. */
public interface WebSocketEvents {
    /** The WebSocket is open. */
    void onOpen(WebSocketLink link);

    /** A complete message arrived. */
    void onText(String text);

    /** The peer closed. The code is 1005 if it sent none. */
    void onClose(int code, String reason);

    /** The WebSocket did not open, or broke. EOFException without a message if the peer cut the connection. */
    void onError(Throwable error);
}
