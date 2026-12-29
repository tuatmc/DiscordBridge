package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/** Sends frames in order on its own thread, so that callers never wait for the peer. */
final class FrameWriter {
    private static final int FINAL = 0x80;
    private static final int MASKED = 0x80;
    private static final int MASK_LENGTH = 4;
    private static final int MAX_HEAD = 14;

    private final Connection connection;
    private final BlockingQueue<Frame> waiting = new LinkedBlockingQueue<>();
    private final SecureRandom random = new SecureRandom();

    /** Takes the open connection. */
    FrameWriter(Connection connection) {
        this.connection = connection;
    }

    /** Sends after the frames before. Does not wait. */
    void add(Frame frame) {
        waiting.add(frame);
    }

    /** Sends until a close frame is sent. Nothing may follow it. */
    void run() throws IOException, InterruptedException {
        Frame frame;
        do {
            frame = waiting.take();
            connection.write(encode(frame));
        } while (frame.type() != Frame.CLOSE);
    }

    private byte[] encode(Frame frame) {
        byte[] data = frame.data();
        byte[] mask = new byte[MASK_LENGTH];
        random.nextBytes(mask);
        ByteBuffer bytes = ByteBuffer.allocate(MAX_HEAD + data.length);
        bytes.put((byte) (FINAL | frame.type()));
        putLength(bytes, data.length);
        bytes.put(mask);
        for (int i = 0; i < data.length; i++) {
            bytes.put((byte) (data[i] ^ mask[i % MASK_LENGTH]));
        }
        return Arrays.copyOf(bytes.array(), bytes.position());
    }

    private static void putLength(ByteBuffer bytes, int length) {
        if (length < 126) {
            bytes.put((byte) (MASKED | length));
        } else if (length < 65536) {
            bytes.put((byte) (MASKED | 126)).putShort((short) length);
        } else {
            bytes.put((byte) (MASKED | 127)).putLong(length);
        }
    }
}
