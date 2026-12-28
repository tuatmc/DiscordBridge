package dev.sugawa.discordnotify.net;

import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.CLOSE;
import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.CONTINUATION;
import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.FINAL;
import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.PING;
import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.PONG;
import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.RESERVED_BIT;
import static dev.sugawa.discordnotify.net.FakeWebSocketPeer.TEXT;
import static dev.sugawa.discordnotify.net.RecordingEvents.ERROR;
import static dev.sugawa.discordnotify.net.RecordingEvents.OPEN;
import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** What every transport does with WebSockets. */
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class TransportWebSocketTest {
    private static final String LONG_TEXT = repeat("あ😀", 20_000);
    private static final int TEXTS = 100;

    private final RecordingEvents events = new RecordingEvents();
    private FakeServer server;

    @BeforeEach
    void start() throws IOException {
        server = new FakeServer();
    }

    @AfterEach
    void stop() throws IOException {
        server.close();
    }

    @Test
    void exchangesTexts() throws Exception {
        FakeWebSocketPeer peer = open();
        assertEquals("/?v=10", peer.path());
        for (String text : new String[] {"a あ 😀", LONG_TEXT}) {
            events.link().send(text);
            assertEquals(text, peer.readText());
            peer.send(text);
            assertEquals("text " + text, events.next());
        }
    }

    @Test
    void joinsFragmentsAndAnswersPings() throws Exception {
        FakeWebSocketPeer peer = open();
        byte[] text = "a あ".getBytes(StandardCharsets.UTF_8);
        byte[] ping = {1, 2, 3};
        peer.sendFrame(TEXT, Arrays.copyOf(text, 3));
        peer.sendFrame(FINAL | PING, ping);
        peer.sendFrame(CONTINUATION, new byte[0]);
        peer.sendFrame(FINAL | CONTINUATION, Arrays.copyOfRange(text, 3, text.length));
        assertEquals("text a あ", events.next());
        assertArrayEquals(ping, peer.readMessage(PONG));
        assertTrue(events.staysQuiet());
    }

    @Test
    void reportsCloseOfThePeerOnce() throws Exception {
        FakeWebSocketPeer peer = open();
        peer.close(4004, "Authentication failed");
        assertEquals("close 4004 Authentication failed", events.next());
        peer.drop();
        assertTrue(events.staysQuiet());
    }

    @Test
    void reportsCloseWithoutCode() throws Exception {
        open().sendFrame(FINAL | CLOSE, new byte[0]);
        assertEquals("close 1005 ", events.next());
    }

    @Test
    void neverBlocksAndKeepsTheOrder() throws Exception {
        FakeWebSocketPeer peer = open();
        sendMoreThanFits();
        for (int i = 0; i < TEXTS; i++) {
            assertEquals(i + " " + LONG_TEXT, peer.readText());
        }
    }

    @Test
    void abortsWhileTheConnectionIsFull() throws Exception {
        FakeWebSocketPeer peer = open();
        sendMoreThanFits();
        events.link().abort();
        peer.awaitClosed();
    }

    @Test
    void abortsIdleConnection() throws Exception {
        FakeWebSocketPeer peer = open();
        events.link().abort();
        peer.awaitClosed();
    }

    @Test
    void failsWhenTheHandshakeIsRefused() throws Exception {
        connect(Duration.ofSeconds(20));
        server.accept().reply("401 Unauthorized", "no");
        assertEquals(ERROR, events.next());
        assertTrue(events.staysQuiet());
    }

    @Test
    void failsWhenTheHandshakeIsNotAnswered() throws Exception {
        long start = System.nanoTime();
        connect(Duration.ofMillis(300));
        server.accept();
        assertEquals(ERROR, events.next());
        long millis = Duration.ofNanos(System.nanoTime() - start).toMillis();
        assertTrue(millis >= 300 && millis < 3000, () -> "Took " + millis + " ms");
    }

    @Test
    void failsOnceWhenTheConnectionIsCut() throws Exception {
        open().drop();
        assertEquals(ERROR, events.next());
        events.link().send("late");
        assertTrue(events.staysQuiet());
    }

    @Test
    void deliversTextThatComesWithTheHandshake() throws Exception {
        connect(Duration.ofSeconds(20));
        FakeWebSocketPeer.upgradeWith(server.accept(), "hello");
        assertEquals(OPEN, events.next());
        assertEquals("text hello", events.next());
    }

    /** Every read of the peer checks that the frames are masked. */
    @Test
    void offersNoExtension() throws Exception {
        connect(Duration.ofSeconds(20));
        assertNull(server.accept().header("Sec-WebSocket-Extensions"));
    }

    @Test
    void failsWhenTheAcceptKeyIsWrong() throws Exception {
        connect(Duration.ofSeconds(20));
        server.accept().write(FakeWebSocketPeer.handshake("AAAAAAAAAAAAAAAAAAAAAAAAAAA="));
        assertEquals(ERROR, events.next());
        assertTrue(events.staysQuiet());
    }

    @Test
    void failsOnReservedBits() throws Exception {
        open().sendFrame(FINAL | RESERVED_BIT | TEXT, new byte[] {'a'});
        assertEquals(ERROR, events.next());
        assertTrue(events.staysQuiet());
    }

    @Test
    void closesWithTheGivenCode() throws Exception {
        FakeWebSocketPeer peer = open();
        events.link().close(4000);
        assertEquals(4000, peer.readCloseCode());
        peer.close(4000, "");
        peer.awaitClosed();
    }

    private FakeWebSocketPeer open() throws Exception {
        connect(Duration.ofSeconds(20));
        FakeWebSocketPeer peer = FakeWebSocketPeer.upgrade(server.accept());
        assertEquals(OPEN, events.next());
        return peer;
    }

    private void connect(Duration timeout) {
        Transports.create().connect(URI.create("ws://127.0.0.1:" + server.port() + "/?v=10"), timeout, events);
    }

    /** Would never return if sending waited for the peer, which does not read yet. */
    private void sendMoreThanFits() {
        for (int i = 0; i < TEXTS; i++) {
            events.link().send(i + " " + LONG_TEXT);
        }
    }
}
