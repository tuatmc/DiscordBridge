package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** GET /gateway とWebSocketだけを話す偽のDiscord. 何を返すかはテストが決める. */
public final class FakeGateway implements AutoCloseable {
    private static final int TIMEOUT_MILLIS = 10_000;

    private final ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    private final BlockingQueue<FakeGatewayPeer> peers = new LinkedBlockingQueue<>();
    private final AtomicInteger addressRequests = new AtomicInteger();

    public FakeGateway() throws IOException {
        Thread thread = new Thread(this::acceptAll, "FakeGateway");
        thread.setDaemon(true);
        thread.start();
    }

    URI apiBase() {
        return URI.create("http://127.0.0.1:" + server.getLocalPort());
    }

    public String socketUrl(String path) {
        return "ws://127.0.0.1:" + server.getLocalPort() + path;
    }

    int addressRequests() {
        return addressRequests.get();
    }

    /** 次の接続を待つ. */
    public FakeGatewayPeer accept() throws InterruptedException {
        FakeGatewayPeer peer = acceptWithin(TIMEOUT_MILLIS);
        if (peer == null) {
            throw new AssertionError("No connection");
        }
        return peer;
    }

    /** 次の接続を待つ. 来なければnull. */
    public FakeGatewayPeer acceptWithin(long millis) throws InterruptedException {
        return peers.poll(millis, TimeUnit.MILLISECONDS);
    }

    static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Override
    public void close() throws IOException {
        server.close();
    }

    private void acceptAll() {
        while (!server.isClosed()) {
            try {
                handle(server.accept());
            } catch (IOException closed) {
                continue;
            }
        }
    }

    private void handle(Socket socket) throws IOException {
        socket.setSoTimeout(TIMEOUT_MILLIS);
        BufferedReader reader =
                new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1), 1);
        String path = reader.readLine().split(" ")[1];
        String key = null;
        for (String line = reader.readLine(); !line.isEmpty(); line = reader.readLine()) {
            if (line.toLowerCase().startsWith("sec-websocket-key:")) {
                key = line.substring(line.indexOf(':') + 1).strip();
            }
        }
        if (key == null) {
            addressRequests.incrementAndGet();
            sendAddress(socket);
        } else {
            peers.add(FakeGatewayPeer.upgrade(socket, path, key));
        }
    }

    private void sendAddress(Socket socket) throws IOException {
        String body = "{\"url\":\"" + socketUrl("") + "\"}";
        String head = "HTTP/1.1 200 OK\r\nConnection: close\r\nContent-Length: " + body.length() + "\r\n\r\n";
        socket.getOutputStream().write((head + body).getBytes(StandardCharsets.US_ASCII));
        socket.close();
    }
}
