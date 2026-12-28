package dev.sugawa.discordnotify.net;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/** Reads the body of a reply. */
final class HttpBody {
    private static final int MAX_BYTES = 32 * 1024 * 1024;
    private static final int NO_CONTENT = 204;
    private static final int NOT_MODIFIED = 304;

    private final InputStream input;
    private final ByteArrayOutputStream body = new ByteArrayOutputStream();
    private final byte[] buffer = new byte[8192];

    private HttpBody(InputStream input) {
        this.input = input;
    }

    /** Reads the body that belongs to the head. */
    static byte[] read(HttpHead head, InputStream input) throws IOException {
        HttpBody reader = new HttpBody(input);
        if (head.status() != NO_CONTENT && head.status() != NOT_MODIFIED) {
            reader.readAs(head.header("Transfer-Encoding"), head.header("Content-Length"));
        }
        return reader.body.toByteArray();
    }

    private void readAs(String transferEncoding, String contentLength) throws IOException {
        if (transferEncoding != null) {
            readChunks(transferEncoding);
        } else if (contentLength != null) {
            readExactly(parseSize(contentLength, 10));
        } else {
            readToEnd();
        }
    }

    private void readChunks(String transferEncoding) throws IOException {
        if (!transferEncoding.equalsIgnoreCase("chunked")) {
            throw new IOException("Unknown transfer encoding: " + transferEncoding);
        }
        for (int size = readChunkSize(); size > 0; size = readChunkSize()) {
            readExactly(size);
            if (!HttpHead.readLine(input).isEmpty()) {
                throw new IOException("A chunk is longer than its size");
            }
        }
        HttpHead.readHeaders(input);
    }

    private int readChunkSize() throws IOException {
        return parseSize(HttpHead.readLine(input).split(";", 2)[0].trim(), 16);
    }

    private void readExactly(int size) throws IOException {
        int remaining = size;
        while (remaining > 0) {
            int count = input.read(buffer, 0, Math.min(buffer.length, remaining));
            if (count < 0) {
                throw new EOFException("The connection ended before the reply was complete");
            }
            append(count);
            remaining -= count;
        }
    }

    private void readToEnd() throws IOException {
        for (int count = input.read(buffer); count >= 0; count = input.read(buffer)) {
            append(count);
        }
    }

    private void append(int count) throws IOException {
        if (count > MAX_BYTES - body.size()) {
            throw new IOException("The reply is too large");
        }
        body.write(buffer, 0, count);
    }

    private static int parseSize(String size, int radix) throws IOException {
        try {
            int parsed = Integer.parseInt(size, radix);
            if (parsed >= 0) {
                return parsed;
            }
        } catch (NumberFormatException e) {
            throw new IOException("The reply has an invalid size", e);
        }
        throw new IOException("The reply has a negative size");
    }
}
