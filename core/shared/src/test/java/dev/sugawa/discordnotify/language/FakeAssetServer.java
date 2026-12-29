package dev.sugawa.discordnotify.language;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigInteger;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Stands in for the servers of Mojang. */
final class FakeAssetServer implements AutoCloseable {
    final AtomicInteger requests = new AtomicInteger();

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    private final Map<String, byte[]> files = new ConcurrentHashMap<>();
    private final Map<String, Gate> gates = new ConcurrentHashMap<>();

    FakeAssetServer(String version, Map<String, String> languages) throws IOException {
        StringJoiner objects = new StringJoiner(",", "{\"objects\": {", "}}");
        languages.forEach((code, json) -> {
            files.put(objectPath(json), bytes(json));
            objects.add(String.format("\"minecraft/lang/%s.json\": {\"hash\": \"%s\"}", code, sha1(json)));
        });
        String details = String.format("{\"assetIndex\": %s}", publish("/index.json", objects.toString()));
        String link = publish("/version.json", details);
        files.put(
                "/manifest.json",
                bytes(String.format("{\"versions\": [{\"id\": \"%s\", %s]}", version, link.substring(1))));
        server.setExecutor(executor);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            String path = exchange.getRequestURI().getPath();
            awaitGate(path);
            byte[] body = files.get(path);
            exchange.sendResponseHeaders(body == null ? 404 : 200, body == null ? -1 : body.length);
            if (body != null) {
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        server.start();
    }

    URI url(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    void corrupt(String json) {
        files.put(objectPath(json), bytes(json.substring(1)));
    }

    void restore(String json) {
        files.put(objectPath(json), bytes(json));
    }

    Gate hold(String json) {
        Gate gate = new Gate();
        gates.put(objectPath(json), gate);
        return gate;
    }

    @Override
    public void close() {
        gates.values().forEach(gate -> gate.opened.countDown());
        server.stop(0);
        executor.shutdownNow();
    }

    private String publish(String path, String json) {
        files.put(path, bytes(json));
        return String.format("{\"url\": \"%s\", \"sha1\": \"%s\"}", url(path), sha1(json));
    }

    private void awaitGate(String path) {
        Gate gate = gates.get(path);
        if (gate != null) {
            try {
                gate.reached.countDown();
                gate.opened.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static String objectPath(String json) {
        return "/objects/" + sha1(json).substring(0, 2) + "/" + sha1(json);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String sha1(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(bytes(text));
            return String.format("%040x", new BigInteger(1, hash));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Holds back a reply. */
    static final class Gate {
        final CountDownLatch reached = new CountDownLatch(1);
        final CountDownLatch opened = new CountDownLatch(1);
    }
}
