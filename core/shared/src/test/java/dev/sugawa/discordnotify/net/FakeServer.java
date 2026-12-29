package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** A local server. The test accepts each connection and decides what to answer. */
public final class FakeServer implements AutoCloseable {
    private static final int TIMEOUT_MILLIS = 10_000;

    private final ServerSocket server;
    /** Kept because the garbage collector closes sockets that nobody holds. */
    private final Queue<FakeConnection> connections = new ConcurrentLinkedQueue<>();

    public FakeServer() throws IOException {
        server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        // Without a fixed small buffer, the system could take in everything that a test sends
        server.setReceiveBufferSize(16_384);
    }

    public int port() {
        return server.getLocalPort();
    }

    /** Waits for the next connection and reads the head of its request. */
    public FakeConnection accept() throws IOException {
        server.setSoTimeout(TIMEOUT_MILLIS);
        FakeConnection connection = new FakeConnection(server.accept(), TIMEOUT_MILLIS);
        connections.add(connection);
        return connection;
    }

    public boolean staysQuiet() throws IOException {
        server.setSoTimeout(200);
        try {
            server.accept().close();
            return false;
        } catch (SocketTimeoutException expected) {
            return true;
        }
    }

    public boolean isClosed() {
        return server.isClosed();
    }

    @Override
    public void close() throws IOException {
        server.close();
        for (FakeConnection connection : connections) {
            connection.drop();
        }
    }
}
