package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.net.FakeWebSocketPeer;
import java.io.IOException;

/** A gateway connection as seen by the fake Discord. */
public final class FakeGatewayPeer {
    private final FakeWebSocketPeer socket;

    FakeGatewayPeer(FakeWebSocketPeer socket) {
        this.socket = socket;
    }

    String path() {
        return socket.path();
    }

    public void hello(int heartbeatMillis) throws IOException {
        send("{\"op\":10,\"d\":{\"heartbeat_interval\":" + heartbeatMillis + "}}");
    }

    public void event(String name, int sequence, String data) throws IOException {
        send("{\"op\":0,\"t\":\"" + name + "\",\"s\":" + sequence + ",\"d\":" + data + "}");
    }

    void send(String text) throws IOException {
        socket.send(text);
    }

    void sendInFragments(String text, int size) throws IOException {
        socket.sendInFragments(text, size);
    }

    void close(int code) throws IOException {
        socket.close(code, "");
    }

    /** Cuts the connection without a close code. */
    void drop() throws IOException {
        socket.drop();
    }

    /** The next payload that is not a heartbeat. */
    public JsonObject read() throws IOException {
        JsonObject payload = readAny();
        while (payload.get("op").getAsInt() == GatewayPayloads.HEARTBEAT) {
            payload = readAny();
        }
        return payload;
    }

    /** The next payload. */
    JsonObject readAny() throws IOException {
        return FakeGateway.json(socket.readText());
    }

    /** Reads until the client closes, and returns the close code. */
    public int readCloseCode() throws IOException {
        return socket.readCloseCode();
    }
}
