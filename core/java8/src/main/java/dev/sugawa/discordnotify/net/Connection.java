package dev.sugawa.discordnotify.net;

import java.io.BufferedInputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.UnknownHostException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** A TCP connection, with TLS if wanted. Can be closed from any thread, also while it opens. */
final class Connection implements Closeable {
    private final Socket tcp = new Socket(Proxy.NO_PROXY);
    private InputStream input;
    private OutputStream output;

    /** Connects. The address may be unresolved. */
    void open(String host, int port) throws IOException {
        InetSocketAddress address = new InetSocketAddress(host, port);
        if (address.isUnresolved()) {
            throw new UnknownHostException(host);
        }
        tcp.connect(address);
        tcp.setTcpNoDelay(true);
        input = tcp.getInputStream();
        output = tcp.getOutputStream();
    }

    /** Starts TLS and checks that the certificate belongs to the host. */
    void secure(SSLSocketFactory factory, String host, int port) throws IOException {
        SSLSocket tls = (SSLSocket) factory.createSocket(tcp, host, port, true);
        SSLParameters parameters = tls.getSSLParameters();
        parameters.setEndpointIdentificationAlgorithm("HTTPS");
        tls.setSSLParameters(parameters);
        tls.startHandshake();
        input = tls.getInputStream();
        output = tls.getOutputStream();
    }

    /** Buffers the input from now on. Before TLS, it could take in bytes of the handshake. */
    void buffer() {
        input = new BufferedInputStream(input);
    }

    /** What the peer sends. */
    InputStream input() {
        return input;
    }

    /** Sends at once. */
    void write(byte[] bytes) throws IOException {
        output.write(bytes);
        output.flush();
    }

    /** Closes the TCP socket. Closing the TLS one would wait for a blocked write. */
    @Override
    public void close() throws IOException {
        tcp.close();
    }
}
