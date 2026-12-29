package dev.sugawa.discordnotify.discord.rest;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.sugawa.discordnotify.util.Json;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** A fake Discord that gives the replies in order, and 200 after the last one. */
public final class FakeDiscord implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Queue<Reply> replies = new ConcurrentLinkedQueue<>();
    private final BlockingQueue<Request> requests = new LinkedBlockingQueue<>();

    public FakeDiscord(Reply... replies) throws IOException {
        this.replies.addAll(Arrays.asList(replies));
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::handle);
        server.setExecutor(executor);
        server.start();
    }

    public URI apiBase() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v10");
    }

    public Request next() throws InterruptedException {
        Request request = requests.poll(5, TimeUnit.SECONDS);
        if (request == null) {
            throw new AssertionError("No request arrived");
        }
        return request;
    }

    public boolean staysQuiet() throws InterruptedException {
        return requests.poll(150, TimeUnit.MILLISECONDS) == null;
    }

    /** Answers GET /gateway with this URL. */
    public void serveGateway(String socketUrl) {
        byte[] body = ("{\"url\":\"" + socketUrl + "\"}").getBytes(StandardCharsets.UTF_8);
        server.createContext("/api/v10/gateway", exchange -> {
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private void handle(HttpExchange exchange) throws IOException {
        Reply reply = replies.isEmpty() ? Reply.status(200) : replies.remove();
        requests.add(new Request(
                exchange.getRequestURI().getPath(),
                exchange.getRequestHeaders().getFirst("Authorization"),
                exchange.getRequestHeaders().getFirst("User-Agent"),
                readJson(exchange.getRequestBody())));
        try {
            Thread.sleep(reply.delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (reply.retryAfter != null) {
            exchange.getResponseHeaders().set("Retry-After", reply.retryAfter);
        }
        byte[] bytes = reply.body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(reply.status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static JsonObject readJson(InputStream body) {
        return Json.parse(new InputStreamReader(body, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }

    /** What arrived. */
    public static final class Request {
        private final String path;
        private final String authorization;
        private final String userAgent;
        private final JsonObject body;

        Request(String path, String authorization, String userAgent, JsonObject body) {
            this.path = path;
            this.authorization = authorization;
            this.userAgent = userAgent;
            this.body = body;
        }

        public String path() {
            return path;
        }

        public String authorization() {
            return authorization;
        }

        public String content() {
            return body.get("content").getAsString();
        }

        String userAgent() {
            return userAgent;
        }

        JsonObject body() {
            return body;
        }

        String nonce() {
            return body.get("nonce").getAsString();
        }

        /** Everything, to compare requests. */
        @Override
        public String toString() {
            return String.join(" ", path, authorization, userAgent, body.toString());
        }
    }

    /** What to answer, and when. */
    public static final class Reply {
        private final int status;
        private final String retryAfter;
        private final String body;
        private final long delayMillis;

        Reply(int status, String retryAfter, String body, long delayMillis) {
            this.status = status;
            this.retryAfter = retryAfter;
            this.body = body;
            this.delayMillis = delayMillis;
        }

        static Reply status(int status) {
            return new Reply(status, null, "{}", 0);
        }
    }
}
