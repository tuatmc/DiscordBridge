package dev.sugawa.discordnotify.neoforge.config;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Writes in place, which keeps permissions and the inode. Restores the previous content after a failure. */
final class InPlaceWriter {
    private InPlaceWriter() {}

    /** Writes a file. Throws ContentLostException only if the previous content could not be restored. */
    static void write(Path path, String text) throws IOException {
        byte[] content = encode(text);
        boolean created = Files.notExists(path);
        try (RandomAccessFile file = new RandomAccessFile(path.toFile(), "rw")) {
            overwrite(file, content);
        } catch (IOException e) {
            if (created) {
                Files.deleteIfExists(path);
            }
            throw e;
        }
    }

    private static byte[] encode(String text) throws IOException {
        ByteBuffer encoded = StandardCharsets.UTF_8.newEncoder().encode(CharBuffer.wrap(text));
        byte[] content = new byte[encoded.remaining()];
        encoded.get(content);
        return content;
    }

    /** Replaces the content. Syncs before truncating, so that a power failure does not lose just the old end. */
    static void overwrite(RandomAccessFile file, byte[] content) throws IOException {
        byte[] original = new byte[(int) file.length()];
        file.readFully(original);
        reserve(file, original.length, content.length);
        try {
            file.seek(0);
            file.write(content);
            file.getFD().sync();
            file.setLength(content.length);
        } catch (IOException e) {
            restore(file, original, e);
            throw e;
        }
    }

    /** Fills the missing length with blank lines, so that a full disk fails before the content is touched. */
    private static void reserve(RandomAccessFile file, int length, int newLength) throws IOException {
        if (newLength <= length) {
            return;
        }
        byte[] blankLines = new byte[newLength - length];
        Arrays.fill(blankLines, (byte) '\n');
        try {
            file.seek(length);
            file.write(blankLines);
            file.getFD().sync();
        } catch (IOException e) {
            file.setLength(length);
            throw e;
        }
    }

    /** Writes back only what was overwritten. */
    private static void restore(RandomAccessFile file, byte[] original, IOException cause) throws IOException {
        try {
            int overwritten = (int) Math.min(file.getFilePointer(), original.length);
            file.seek(0);
            file.write(original, 0, overwritten);
            file.setLength(original.length);
        } catch (IOException e) {
            cause.addSuppressed(e);
            throw new ContentLostException(cause);
        }
    }
}
