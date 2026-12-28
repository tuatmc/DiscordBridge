package dev.sugawa.discordnotify.net;

import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.EOFException;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** What only this transport has to decide itself. */
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SocketTransportTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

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
    void asksForOneSimpleReply() throws Exception {
        Future<HttpReply> reply = get();
        FakeConnection connection = server.accept();
        assertEquals("127.0.0.1:" + server.port(), connection.header("Host"));
        assertEquals("close", connection.header("Connection"));
        assertNull(connection.header("Accept-Encoding"));
        connection.write("HTTP/1.1 100 Continue\n\nHTTP/1.1 103 Early Hints\nLink: x\n\n");
        connection.write("HTTP/1.1 200 OK\nContent-Length: 1\n\na");
        assertEquals(200, reply.get().status());
        assertEquals("a", reply.get().text());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "SSH-2.0-x\n",
                "HTTP/1.1 200 OK\nno colon\n\n",
                "HTTP/1.1 200 OK\nContent-Length: -1\n\n",
                "HTTP/1.1 200 OK\nContent-Length: 5\n\nabcd",
                "HTTP/1.1 200 OK\nTransfer-Encoding: chunked\n\n3\nabcdef\n0\n\n",
                "HTTP/1.1 200 OK\nTransfer-Encoding: chunked\n\n3\nabc\n"
            })
    void rejectsBrokenReplies(String broken) throws Exception {
        assertFailsAfter(broken);
    }

    @Test
    void limitsHeaders() throws Exception {
        assertFailsAfter("HTTP/1.1 200 OK\nA: " + repeat("a", 9000) + "\n\n");
        assertFailsAfter("HTTP/1.1 200 OK\n" + repeat("A: a\n", 101) + "\n");
    }

    @Test
    void doesNotQuoteInvalidHeaders() {
        HttpCall call = HttpCall.get(url("http")).header("Authorization", "Bot secret\nX: y");
        IOException error = assertThrows(IOException.class, () -> transport.exchange(call, TIMEOUT));
        assertInstanceOf(IllegalArgumentException.class, error.getCause());
        assertFalse((error + " " + error.getCause()).contains("secret"));
    }

    @Test
    void reportsCutConnectionWithoutMessage() throws Exception {
        CompletableFuture<Throwable> failure = new CompletableFuture<>();
        transport.connect(url("ws"), TIMEOUT, new RecordingFailure(failure));
        FakeWebSocketPeer.upgrade(server.accept()).drop();
        assertTrue(failure.get() instanceof EOFException);
        assertNull(failure.get().getMessage());
    }

    private void assertFailsAfter(String broken) throws Exception {
        Future<HttpReply> reply = get();
        FakeConnection connection = server.accept();
        connection.write(broken);
        connection.socket().shutdownOutput();
        Throwable cause = assertThrows(ExecutionException.class, reply::get).getCause();
        assertTrue(cause instanceof IOException && !(cause instanceof SocketTimeoutException), () -> "Got " + cause);
    }

    private Future<HttpReply> get() {
        return executor.submit(() -> transport.exchange(HttpCall.get(url("http")), TIMEOUT));
    }

    private URI url(String scheme) {
        return URI.create(scheme + "://127.0.0.1:" + server.port());
    }

    private static final class RecordingFailure implements WebSocketEvents {
        private final CompletableFuture<Throwable> failure;

        RecordingFailure(CompletableFuture<Throwable> failure) {
            this.failure = failure;
        }

        @Override
        public void onOpen(WebSocketLink link) {}

        @Override
        public void onText(String text) {}

        @Override
        public void onClose(int code, String reason) {}

        @Override
        public void onError(Throwable error) {
            failure.complete(error);
        }
    }
}
