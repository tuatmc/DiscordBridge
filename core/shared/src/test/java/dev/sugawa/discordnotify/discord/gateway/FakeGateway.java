package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.net.FakeConnection;
import dev.sugawa.discordnotify.net.FakeServer;
import dev.sugawa.discordnotify.net.FakeWebSocketPeer;
import dev.sugawa.discordnotify.util.Json;
import java.io.IOException;
import java.net.URI;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** A fake Discord that knows only GET /gateway and WebSockets. The test decides what to send. */
public final class FakeGateway implements AutoCloseable {
    private static final int TIMEOUT_MILLIS = 10_000;

    private final FakeServer server = new FakeServer();
    private final BlockingQueue<FakeGatewayPeer> peers = new LinkedBlockingQueue<>();
    private final AtomicInteger addressRequests = new AtomicInteger();

    public FakeGateway() throws IOException {
        Thread thread = new Thread(this::acceptAll, "FakeGateway");
        thread.setDaemon(true);
        thread.start();
    }

    URI apiBase() {
        return URI.create("http://127.0.0.1:" + server.port());
    }

    public String socketUrl(String path) {
        return "ws://127.0.0.1:" + server.port() + path;
    }

    int addressRequests() {
        return addressRequests.get();
    }

    /** Waits for the next connection. */
    public FakeGatewayPeer accept() throws InterruptedException {
        FakeGatewayPeer peer = acceptWithin(TIMEOUT_MILLIS);
        if (peer == null) {
            throw new AssertionError("No connection");
        }
        return peer;
    }

    /** Waits for the next connection. Null if there is none. */
    public FakeGatewayPeer acceptWithin(long millis) throws InterruptedException {
        return peers.poll(millis, TimeUnit.MILLISECONDS);
    }

    static JsonObject json(String text) {
        return Json.parse(text).getAsJsonObject();
    }

    @Override
    public void close() throws IOException {
        server.close();
    }

    private void acceptAll() {
        while (!server.isClosed()) {
            try {
                handle(server.accept());
            } catch (IOException timedOutOrClosed) {
                continue;
            }
        }
    }

    private void handle(FakeConnection connection) throws IOException {
        if (connection.header("Sec-WebSocket-Key") == null) {
            addressRequests.incrementAndGet();
            connection.reply("200 OK", "{\"url\":\"" + socketUrl("") + "\"}");
        } else {
            peers.add(new FakeGatewayPeer(FakeWebSocketPeer.upgrade(connection)));
        }
    }
}
