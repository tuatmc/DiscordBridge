package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonObject;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/** 偽のDiscordから見た1本の接続. */
public final class FakeGatewayPeer {
    private static final String WEBSOCKET_ID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int CONTINUATION = 0;
    private static final int TEXT = 1;
    private static final int CLOSE = 8;

    private final Socket socket;
    private final DataInputStream input;
    private final String path;

    private FakeGatewayPeer(Socket socket, String path) throws IOException {
        this.socket = socket;
        this.input = new DataInputStream(socket.getInputStream());
        this.path = path;
    }

    static FakeGatewayPeer upgrade(Socket socket, String path, String key) throws IOException {
        String response = "HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + acceptKey(key) + "\r\n\r\n";
        socket.getOutputStream().write(response.getBytes(StandardCharsets.US_ASCII));
        return new FakeGatewayPeer(socket, path);
    }

    String path() {
        return path;
    }

    public void hello(int heartbeatMillis) throws IOException {
        send("{\"op\":10,\"d\":{\"heartbeat_interval\":" + heartbeatMillis + "}}");
    }

    public void event(String name, int sequence, String data) throws IOException {
        sendInFragments(
                "{\"op\":0,\"t\":\"" + name + "\",\"s\":" + sequence + ",\"d\":" + data + "}", Integer.MAX_VALUE);
    }

    void send(String text) throws IOException {
        sendInFragments(text, Integer.MAX_VALUE);
    }

    void sendInFragments(String text, int size) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        int start = 0;
        while (start < bytes.length) {
            int length = Math.min(size, bytes.length - start);
            boolean last = start + length == bytes.length;
            writeFrame((last ? 0x80 : 0) | (start == 0 ? TEXT : CONTINUATION), bytes, start, length);
            start += length;
        }
    }

    public void close(int code) throws IOException {
        writeFrame(0x80 | CLOSE, new byte[] {(byte) (code >> 8), (byte) code}, 0, 2);
    }

    /** 切断コードを送らずに切る. */
    void drop() throws IOException {
        socket.close();
    }

    /** 次のheartbeat以外の内容. */
    public JsonObject read() throws IOException {
        JsonObject payload = readAny();
        while (payload.get("op").getAsInt() == GatewayPayloads.HEARTBEAT) {
            payload = readAny();
        }
        return payload;
    }

    /** 次の内容. */
    JsonObject readAny() throws IOException {
        byte[] frame = readFrame(TEXT);
        return FakeGateway.json(new String(frame, StandardCharsets.UTF_8));
    }

    /** 閉じられるまで読み, 切断コードを返す. */
    public int readCloseCode() throws IOException {
        byte[] frame = readFrame(CLOSE);
        return (frame[0] & 0xff) << 8 | frame[1] & 0xff;
    }

    private byte[] readFrame(int wantedOpcode) throws IOException {
        while (true) {
            int opcode = input.readUnsignedByte() & 0x0f;
            byte[] data = readMasked();
            if (opcode == wantedOpcode) {
                return data;
            }
            if (opcode == CLOSE) {
                throw new IOException("Closed with " + ((data[0] & 0xff) << 8 | data[1] & 0xff));
            }
        }
    }

    private byte[] readMasked() throws IOException {
        int length = input.readUnsignedByte() & 0x7f;
        if (length == 126) {
            length = input.readUnsignedShort();
        }
        byte[] mask = input.readNBytes(4);
        byte[] data = input.readNBytes(length);
        for (int i = 0; i < data.length; i++) {
            data[i] ^= mask[i % 4];
        }
        return data;
    }

    private synchronized void writeFrame(int head, byte[] data, int start, int length) throws IOException {
        ByteArrayOutputStream frame = new ByteArrayOutputStream(length + 10);
        frame.write(head);
        if (length < 126) {
            frame.write(length);
        } else if (length < 65536) {
            frame.write(126);
            frame.write(length >> 8);
            frame.write(length);
        } else {
            frame.write(127);
            frame.writeBytes(ByteBuffer.allocate(Long.BYTES).putLong(length).array());
        }
        frame.write(data, start, length);
        socket.getOutputStream().write(frame.toByteArray());
    }

    private static String acceptKey(String key) {
        try {
            byte[] hash =
                    MessageDigest.getInstance("SHA-1").digest((key + WEBSOCKET_ID).getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
