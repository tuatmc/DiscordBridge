package dev.sugawa.discordnotify.net;

import static dev.sugawa.discordnotify.net.RecordingEvents.ERROR;
import static dev.sugawa.discordnotify.net.RecordingEvents.OPEN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.net.ssl.ExtendedSSLSession;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSocket;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** What every transport does with TLS and proxies. The host names exist only behind the proxy. */
@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class TransportProxyTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(20);
    private static final String HOST = "discord.test";

    private static TestCertificate certificate;
    private static TestCertificate untrusted;
    private static SSLContext trust;

    private final ProxySelector previousProxies = ProxySelector.getDefault();
    private final RecordingEvents events = new RecordingEvents();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SSLContext previousContext;
    private FakeServer proxy;

    @BeforeAll
    static void createCertificates(@TempDir Path directory) throws Exception {
        certificate = TestCertificate.create(directory.resolve("trusted"), HOST);
        untrusted = TestCertificate.create(directory.resolve("untrusted"), HOST);
        trust = certificate.client();
    }

    @BeforeEach
    void install() throws Exception {
        previousContext = SSLContext.getDefault();
        proxy = new FakeServer();
        SSLContext.setDefault(trust);
        ProxySelector.setDefault(new HttpsProxy(new InetSocketAddress("127.0.0.1", proxy.port())));
    }

    @AfterEach
    void restore() throws IOException {
        ProxySelector.setDefault(previousProxies);
        SSLContext.setDefault(previousContext);
        executor.shutdownNow();
        proxy.close();
    }

    @Test
    void reachesHttpsThroughTheProxy() throws Exception {
        Future<HttpReply> reply = get(HOST);
        FakeConnection connection = tunnel(HOST).secure(certificate.server());
        assertEquals("GET /gateway HTTP/1.1", connection.requestLine());
        assertEquals(HOST, serverName(connection));
        connection.reply("200 OK", "body");
        assertEquals("body", reply.get().text());
    }

    @Test
    void reachesWssThroughTheProxy() throws Exception {
        connect(HOST);
        FakeConnection connection = tunnel(HOST).secure(certificate.server());
        assertEquals(HOST, serverName(connection));
        FakeWebSocketPeer peer = FakeWebSocketPeer.upgrade(connection);
        assertEquals(OPEN, events.next());
        events.link().send("up");
        assertEquals("up", peer.readText());
        peer.send("down");
        assertEquals("text down", events.next());
    }

    @Test
    void failsWhenTheProxyRefuses() throws Exception {
        for (String status : new String[] {"407 Proxy Authentication Required", "502 Bad Gateway"}) {
            Future<HttpReply> reply = get(HOST);
            proxy.accept().reply(status, "no");
            assertFails(reply);
            connect(HOST);
            proxy.accept().reply(status, "no");
            assertEquals(ERROR, events.next());
        }
    }

    @Test
    void rejectsCertificateOfAnotherHost() throws Exception {
        assertRejects(certificate, "other.test");
    }

    @Test
    void rejectsUntrustedCertificate() throws Exception {
        assertRejects(untrusted, HOST);
    }

    private void assertRejects(TestCertificate shown, String host) throws Exception {
        Future<HttpReply> reply = get(host);
        FakeConnection first = tunnel(host);
        assertThrows(IOException.class, () -> first.secure(shown.server()));
        first.drop();
        assertTrue(assertFails(reply) instanceof SSLException);
        connect(host);
        FakeConnection second = tunnel(host);
        assertThrows(IOException.class, () -> second.secure(shown.server()));
        second.drop();
        assertEquals(ERROR, events.next());
    }

    private Future<HttpReply> get(String host) {
        Transport transport = Transports.create();
        return executor.submit(
                () -> transport.exchange(HttpCall.get(URI.create("https://" + host + "/gateway")), TIMEOUT));
    }

    private void connect(String host) {
        Transports.create().connect(URI.create("wss://" + host + "/"), TIMEOUT, events);
    }

    private FakeConnection tunnel(String host) throws IOException {
        FakeConnection connection = proxy.accept();
        assertEquals("CONNECT " + host + ":443 HTTP/1.1", connection.requestLine());
        connection.write("HTTP/1.1 200 OK\n\n");
        return connection;
    }

    private static IOException assertFails(Future<HttpReply> reply) {
        Throwable cause = assertThrows(ExecutionException.class, reply::get).getCause();
        assertTrue(cause instanceof IOException && !(cause instanceof SocketTimeoutException), () -> "Got " + cause);
        return (IOException) cause;
    }

    private static String serverName(FakeConnection connection) {
        ExtendedSSLSession session = (ExtendedSSLSession) ((SSLSocket) connection.socket()).getSession();
        return ((SNIHostName) session.getRequestedServerNames().get(0)).getAsciiName();
    }

    /** Sends only https through the proxy, so a transport has to ask for wss with an https URL. */
    private static final class HttpsProxy extends ProxySelector {
        private final InetSocketAddress address;

        HttpsProxy(InetSocketAddress address) {
            this.address = address;
        }

        @Override
        public List<Proxy> select(URI uri) {
            return Collections.singletonList(
                    uri.getScheme().equals("https") ? new Proxy(Proxy.Type.HTTP, address) : Proxy.NO_PROXY);
        }

        @Override
        public void connectFailed(URI uri, SocketAddress proxy, IOException error) {}
    }
}
