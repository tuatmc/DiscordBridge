package dev.sugawa.discordnotify.net;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;

/** The server side of a WebSocket. Reads only when the test asks for it. */
public final class FakeWebSocketPeer {
    static final int CONTINUATION = 0;
    static final int TEXT = 1;
    static final int CLOSE = 8;
    static final int PING = 9;
    static final int PONG = 10;
    static final int FINAL = 0x80;
    static final int RESERVED_BIT = 0x40;

    private static final String WEBSOCKET_ID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private final FakeConnection connection;
    private final DataInputStream input;

    private FakeWebSocketPeer(FakeConnection connection) {
        this.connection = connection;
        this.input = connection.input();
    }

    /** Accepts the handshake. */
    public static FakeWebSocketPeer upgrade(FakeConnection connection) throws IOException {
        connection.write(handshake(acceptKey(connection)));
        return new FakeWebSocketPeer(connection);
    }

    /** Accepts the handshake and sends a text in the same write. */
    static FakeWebSocketPeer upgradeWith(FakeConnection connection, String text) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(handshake(acceptKey(connection)).replace("\n", "\r\n").getBytes(StandardCharsets.US_ASCII));
        bytes.write(frame(FINAL | TEXT, text.getBytes(StandardCharsets.UTF_8)));
        connection.write(bytes.toByteArray());
        return new FakeWebSocketPeer(connection);
    }

    static String handshake(String acceptKey) {
        return "HTTP/1.1 101 Switching Protocols\nUpgrade: websocket\nConnection: Upgrade\nSec-WebSocket-Accept: "
                + acceptKey + "\n\n";
    }

    public String path() {
        return connection.path();
    }

    public void send(String text) throws IOException {
        sendInFragments(text, Integer.MAX_VALUE);
    }

    public void sendInFragments(String text, int size) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        int start = 0;
        while (start < bytes.length) {
            int end = start + Math.min(size, bytes.length - start);
            sendFrame(
                    (end == bytes.length ? FINAL : 0) | (start == 0 ? TEXT : CONTINUATION),
                    Arrays.copyOfRange(bytes, start, end));
            start = end;
        }
    }

    public void close(int code, String reason) throws IOException {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        new DataOutputStream(data).writeShort(code);
        data.write(reason.getBytes(StandardCharsets.UTF_8));
        sendFrame(FINAL | CLOSE, data.toByteArray());
    }

    /** Cuts the connection without a close frame. */
    public void drop() throws IOException {
        connection.drop();
    }

    void sendFrame(int head, byte[] data) throws IOException {
        connection.write(frame(head, data));
    }

    /** The next text. Fails if the client closes. */
    public String readText() throws IOException {
        return new String(readMessage(TEXT), StandardCharsets.UTF_8);
    }

    /** Skips everything until the client closes, and returns the close code. */
    public int readCloseCode() throws IOException {
        return codeOf(readMessage(CLOSE));
    }

    /** Skips other messages. */
    byte[] readMessage(int wanted) throws IOException {
        while (true) {
            int head = input.readUnsignedByte();
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            data.write(readData());
            while ((head & FINAL) == 0) {
                head = input.readUnsignedByte() | head & 0x0f;
                data.write(readData());
            }
            if ((head & 0x0f) == wanted) {
                return data.toByteArray();
            }
            if ((head & 0x0f) == CLOSE) {
                throw new IOException("Closed with " + codeOf(data.toByteArray()));
            }
        }
    }

    void awaitClosed() throws IOException {
        connection.awaitClosed();
    }

    private byte[] readData() throws IOException {
        int length = input.readUnsignedByte();
        if (length < 0x80) {
            throw new IOException("The client sent a frame without a mask");
        }
        length &= 0x7f;
        if (length == 126) {
            length = input.readUnsignedShort();
        } else if (length == 127) {
            length = Math.toIntExact(input.readLong());
        }
        byte[] mask = new byte[4];
        input.readFully(mask);
        byte[] data = new byte[length];
        input.readFully(data);
        for (int i = 0; i < data.length; i++) {
            data[i] ^= mask[i % 4];
        }
        return data;
    }

    private static byte[] frame(int head, byte[] data) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(data.length + 10);
        DataOutputStream frame = new DataOutputStream(bytes);
        frame.write(head);
        if (data.length < 126) {
            frame.write(data.length);
        } else if (data.length < 65536) {
            frame.write(126);
            frame.writeShort(data.length);
        } else {
            frame.write(127);
            frame.writeLong(data.length);
        }
        frame.write(data);
        return bytes.toByteArray();
    }

    private static int codeOf(byte[] closeData) {
        return (closeData[0] & 0xff) << 8 | closeData[1] & 0xff;
    }

    private static String acceptKey(FakeConnection connection) {
        String key = connection.header("Sec-WebSocket-Key") + WEBSOCKET_ID;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(key.getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
