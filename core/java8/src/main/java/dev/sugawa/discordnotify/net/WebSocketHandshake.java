package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/** The opening handshake of RFC 6455. Offers no extension. */
final class WebSocketHandshake {
    private static final String ID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int SWITCHING_PROTOCOLS = 101;
    private static final int KEY_LENGTH = 16;

    private WebSocketHandshake() {}

    /** Turns an open connection into a WebSocket. */
    static void perform(Connection connection, URI url) throws IOException {
        String key = createKey();
        connection.write(new HttpRequestHead("GET", url)
                .header("Upgrade", "websocket")
                .header("Connection", "Upgrade")
                .header("Sec-WebSocket-Key", key)
                .header("Sec-WebSocket-Version", "13")
                .bytes());
        check(HttpHead.read(connection.input()), key);
    }

    private static void check(HttpHead reply, String key) throws IOException {
        if (reply.status() != SWITCHING_PROTOCOLS) {
            throw new IOException("The server refused the WebSocket with HTTP " + reply.status());
        }
        boolean accepted = "websocket".equalsIgnoreCase(reply.header("Upgrade"))
                && acceptKey(key).equals(reply.header("Sec-WebSocket-Accept"))
                && reply.header("Sec-WebSocket-Extensions") == null
                && reply.header("Sec-WebSocket-Protocol") == null;
        if (!accepted) {
            throw new IOException("The server sent an invalid WebSocket handshake");
        }
    }

    private static String createKey() {
        byte[] key = new byte[KEY_LENGTH];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private static String acceptKey(String key) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest((key + ID).getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
