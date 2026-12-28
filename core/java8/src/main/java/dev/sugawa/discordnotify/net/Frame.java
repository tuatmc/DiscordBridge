package dev.sugawa.discordnotify.net;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.ProtocolException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/** A WebSocket frame. */
final class Frame {
    /** Continues a message. */
    static final int CONTINUATION = 0;
    /** Starts a text. */
    static final int TEXT = 1;
    /** Closes the WebSocket. */
    static final int CLOSE = 8;
    /** Asks for a pong. */
    static final int PING = 9;
    /** Answers a ping. */
    static final int PONG = 10;
    /** The most bytes of a frame and of a message. */
    static final int MAX_BYTES = 32 * 1024 * 1024;

    /** What onClose reports for a close frame without a code. */
    private static final int NO_CODE = 1005;

    private static final int FINAL = 0x80;
    private static final int RESERVED = 0x70;
    private static final int MASKED = 0x80;
    private static final int MAX_CONTROL_BYTES = 125;

    private final int type;
    private final boolean last;
    private final byte[] data;

    private Frame(int type, boolean last, byte[] data) {
        this.type = type;
        this.last = last;
        this.data = data;
    }

    /** A complete text. */
    static Frame text(String text) {
        return new Frame(TEXT, true, text.getBytes(StandardCharsets.UTF_8));
    }

    /** The answer to a ping with this data. */
    static Frame pong(byte[] data) {
        return new Frame(PONG, true, data);
    }

    /** Closes with a code. */
    static Frame close(int code) {
        return new Frame(
                CLOSE, true, ByteBuffer.allocate(2).putShort((short) code).array());
    }

    /** Answers a close frame with the same code, or without one. */
    static Frame closeLike(Frame received) {
        return received.closeCode() == NO_CODE ? new Frame(CLOSE, true, new byte[0]) : close(received.closeCode());
    }

    /** Reads the next frame of a server. */
    static Frame read(DataInputStream input) throws IOException {
        int head = input.readUnsignedByte();
        int length = input.readUnsignedByte();
        int type = head & 0x0f;
        boolean last = (head & FINAL) != 0;
        if ((head & RESERVED) != 0 || (length & MASKED) != 0) {
            throw new ProtocolException("The server sent an invalid WebSocket frame");
        }
        if (type >= CLOSE && (!last || length > MAX_CONTROL_BYTES)) {
            throw new ProtocolException("The server sent an invalid WebSocket control frame");
        }
        byte[] data = new byte[readLength(input, length)];
        input.readFully(data);
        return new Frame(type, last, data);
    }

    private static int readLength(DataInputStream input, int length) throws IOException {
        long full = length == 127 ? input.readLong() : length == 126 ? input.readUnsignedShort() : length;
        if (full < 0 || full > MAX_BYTES) {
            throw new ProtocolException("The server sent a too large WebSocket frame");
        }
        return (int) full;
    }

    /** The type. */
    int type() {
        return type;
    }

    /** Does the message end here? */
    boolean last() {
        return last;
    }

    /** The data without the mask. */
    byte[] data() {
        return data;
    }

    /** The code of a close frame. */
    int closeCode() {
        return data.length < 2 ? NO_CODE : ByteBuffer.wrap(data).getShort() & 0xffff;
    }

    /** The reason of a close frame. */
    String closeReason() {
        return data.length < 2 ? "" : new String(data, 2, data.length - 2, StandardCharsets.UTF_8);
    }
}
