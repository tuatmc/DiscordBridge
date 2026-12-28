package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Optional;
import javax.net.ssl.SSLContext;

/** Opens connections to URLs. https and wss use TLS and the default HTTP proxy. http and ws go direct. */
final class SocketConnector {
    private static final int HTTPS_PORT = 443;
    private static final int HTTP_PORT = 80;
    private static final int OK = 200;

    private SocketConnector() {}

    /** Opens the connection. The host is not resolved here if there is a proxy. */
    static void open(Connection connection, URI url) throws IOException {
        if (url.getHost() == null) {
            throw new IOException("The URL has no host");
        }
        if (isSecure(url)) {
            openSecure(connection, url.getHost(), portOf(url));
        } else {
            connection.open(url.getHost(), portOf(url));
        }
        connection.buffer();
    }

    private static void openSecure(Connection connection, String host, int port) throws IOException {
        Optional<InetSocketAddress> proxy = findProxy(host, port);
        if (proxy.isPresent()) {
            connection.open(proxy.get().getHostString(), proxy.get().getPort());
            openTunnel(connection, host + ":" + port);
        } else {
            connection.open(host, port);
        }
        connection.secure(defaultContext().getSocketFactory(), host, port);
    }

    /** Asks with https also for wss, because proxy selectors do not know wss. */
    private static Optional<InetSocketAddress> findProxy(String host, int port) {
        ProxySelector selector = ProxySelector.getDefault();
        if (selector == null) {
            return Optional.empty();
        }
        List<Proxy> proxies = selector.select(URI.create("https://" + host + (port == HTTPS_PORT ? "" : ":" + port)));
        return proxies.stream()
                .findFirst()
                .filter(proxy -> proxy.type() == Proxy.Type.HTTP)
                .map(proxy -> (InetSocketAddress) proxy.address());
    }

    private static void openTunnel(Connection connection, String target) throws IOException {
        String request = "CONNECT " + target + " HTTP/1.1\r\nHost: " + target + "\r\n\r\n";
        connection.write(request.getBytes(StandardCharsets.US_ASCII));
        int status = HttpHead.read(connection.input()).status();
        if (status != OK) {
            throw new IOException("The proxy refused the connection with HTTP " + status);
        }
    }

    private static SSLContext defaultContext() throws IOException {
        try {
            return SSLContext.getDefault();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("TLS is not available", e);
        }
    }

    private static boolean isSecure(URI url) {
        return url.getScheme().equalsIgnoreCase("https") || url.getScheme().equalsIgnoreCase("wss");
    }

    private static int portOf(URI url) {
        if (url.getPort() >= 0) {
            return url.getPort();
        }
        return isSecure(url) ? HTTPS_PORT : HTTP_PORT;
    }
}
