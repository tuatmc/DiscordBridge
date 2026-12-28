package dev.sugawa.discordnotify.net;

import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** What every transport does with HTTP. */
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class TransportHttpTest {
    private static final Duration LONG = Duration.ofSeconds(20);
    private static final Duration SHORT = Duration.ofMillis(300);
    private static final String TEXT = "a あ 😀";

    private final Transport transport = Transports.create();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private FakeServer server;

    @BeforeEach
    void start() throws IOException {
        server = new FakeServer();
    }

    @AfterEach
    void stop() throws IOException {
        executor.shutdownNow();
        server.close();
    }

    @Test
    void exchangesGet() throws Exception {
        Future<HttpReply> reply = exchange(HttpCall.get(url("/path?a=b&c=%20")).header("Authorization", "Bot x"));
        FakeConnection connection = server.accept();
        assertEquals("GET /path?a=b&c=%20 HTTP/1.1", connection.requestLine());
        assertEquals("Bot x", connection.header("Authorization"));
        connection.write("HTTP/1.1 202 Accepted\nretry-after: 1.5\nContent-Length: 10\n\n" + TEXT);
        assertEquals(202, reply.get().status());
        assertEquals(Optional.of("1.5"), reply.get().header("Retry-After"));
        assertEquals(Optional.empty(), reply.get().header("Missing"));
        assertEquals(TEXT, reply.get().text());
    }

    @Test
    void exchangesPost() throws Exception {
        Future<HttpReply> reply = exchange(HttpCall.post(url("/post"), TEXT)
                .header("Content-Type", "application/json")
                .header("User-Agent", "test"));
        FakeConnection connection = server.accept();
        assertEquals("POST /post HTTP/1.1", connection.requestLine());
        assertEquals("application/json", connection.header("Content-Type"));
        assertEquals("test", connection.header("User-Agent"));
        assertEquals(TEXT, connection.readBody());
        connection.write("HTTP/1.1 204 No Content\n\n");
        assertEquals(204, reply.get().status());
        assertEquals("", reply.get().text());
    }

    @Test
    void readsBodyInChunks() throws Exception {
        Future<HttpReply> reply = exchange(HttpCall.get(url("/")));
        FakeConnection connection = server.accept();
        connection.write("HTTP/1.1 200 OK\nTransfer-Encoding: chunked\n\n3\nabc\n");
        connection.write("0A;extension=1\n" + repeat("d", 10) + "\n0\n\n");
        assertEquals("abc" + repeat("d", 10), reply.get().text());
    }

    @Test
    void readsBodyUntilTheConnectionEnds() throws Exception {
        String body = repeat("0123456789", 20_000);
        Future<HttpReply> reply = exchange(HttpCall.get(url("/")));
        FakeConnection connection = server.accept();
        connection.write("HTTP/1.1 200 OK\nConnection: close\n\n" + body);
        connection.drop();
        assertEquals(body, reply.get().text());
    }

    @Test
    void deliversBodiesOfErrors() throws Exception {
        for (int status : new int[] {400, 401, 404, 429, 500}) {
            Future<HttpReply> reply = exchange(HttpCall.post(url("/"), "{}"));
            FakeConnection connection = server.accept();
            connection.readBody();
            connection.reply(status + " Error", "body of " + status);
            assertEquals(status, reply.get().status());
            assertEquals("body of " + status, reply.get().text());
        }
    }

    @Test
    void doesNotFollowRedirects() throws Exception {
        Future<HttpReply> reply = exchange(HttpCall.get(url("/")));
        server.accept().write("HTTP/1.1 302 Found\nLocation: " + url("/other") + "\nContent-Length: 0\n\n");
        assertEquals(302, reply.get().status());
        assertTrue(server.staysQuiet());
    }

    @Test
    void timesOutWithoutReply() throws Exception {
        long start = System.nanoTime();
        assertThrows(SocketTimeoutException.class, () -> transport.exchange(HttpCall.get(url("/")), SHORT));
        assertTookShort(start);
    }

    @Test
    void timesOutWhileTheBodyIsSlow() throws Exception {
        long start = System.nanoTime();
        Future<HttpReply> reply = executor.submit(() -> transport.exchange(HttpCall.get(url("/")), SHORT));
        FakeConnection connection = server.accept();
        connection.write("HTTP/1.1 200 OK\nContent-Length: 100000\n\n");
        while (!reply.isDone()) {
            trickle(connection);
        }
        assertFailsWith(SocketTimeoutException.class, reply);
        assertTookShort(start);
    }

    @Test
    void stopsWhenInterrupted() throws Exception {
        Future<HttpReply> reply = exchange(HttpCall.get(url("/")));
        FakeConnection connection = server.accept();
        long start = System.nanoTime();
        executor.shutdownNow();
        assertFailsWith(InterruptedException.class, reply);
        assertTrue(System.nanoTime() - start < Duration.ofSeconds(2).toNanos());
        connection.awaitClosed();
    }

    @Test
    void neverRepeatsPost() throws Exception {
        Future<HttpReply> reply = exchange(HttpCall.post(url("/"), "{}"));
        FakeConnection connection = server.accept();
        connection.readBody();
        connection.drop();
        assertFailsWith(IOException.class, reply);
        assertTrue(server.staysQuiet());
    }

    @Test
    void failsWhenRefused() throws Exception {
        URI url = url("/");
        server.close();
        assertThrows(IOException.class, () -> transport.exchange(HttpCall.get(url), LONG));
    }

    private Future<HttpReply> exchange(HttpCall call) {
        return executor.submit(() -> transport.exchange(call, LONG));
    }

    private URI url(String path) {
        return URI.create("http://127.0.0.1:" + server.port() + path);
    }

    private static void trickle(FakeConnection connection) throws InterruptedException {
        Thread.sleep(20);
        try {
            connection.write("x");
        } catch (IOException closedByClient) {
            return;
        }
    }

    private static void assertFailsWith(Class<? extends Exception> expected, Future<HttpReply> reply) {
        Throwable cause = assertThrows(ExecutionException.class, reply::get).getCause();
        assertTrue(expected.isInstance(cause), () -> "Failed with " + cause);
    }

    private static void assertTookShort(long start) {
        long nanos = System.nanoTime() - start;
        assertTrue(nanos >= SHORT.toNanos() && nanos < Duration.ofSeconds(3).toNanos(), () -> "Took " + nanos + " ns");
    }
}
