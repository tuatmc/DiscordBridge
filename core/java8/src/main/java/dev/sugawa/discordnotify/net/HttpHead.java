package dev.sugawa.discordnotify.net;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The status and headers of a reply. */
final class HttpHead {
    private static final Pattern STATUS_LINE = Pattern.compile("HTTP/1\\.[01] ([1-9]\\d{2})(?: .*)?");
    private static final int SWITCHING_PROTOCOLS = 101;
    private static final int MAX_LINE = 8192;
    private static final int MAX_HEADERS = 100;

    private final int status;
    private final Map<String, String> headers;

    private HttpHead(int status, Map<String, String> headers) {
        this.status = status;
        this.headers = headers;
    }

    /** Reads up to the empty line. Skips interim replies such as 100. */
    static HttpHead read(InputStream input) throws IOException {
        HttpHead head;
        do {
            head = new HttpHead(parseStatus(readLine(input)), readHeaders(input));
        } while (head.status < 200 && head.status != SWITCHING_PROTOCOLS);
        return head;
    }

    /** Reads headers, or the trailers of a chunked body, up to the empty line. Keeps the first value of a name. */
    static Map<String, String> readHeaders(InputStream input) throws IOException {
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int count = 0;
        for (String line = readLine(input); !line.isEmpty(); line = readLine(input)) {
            int colon = line.indexOf(':');
            if (colon <= 0 || ++count > MAX_HEADERS) {
                throw new IOException("The reply has invalid or too many headers");
            }
            headers.putIfAbsent(
                    line.substring(0, colon), line.substring(colon + 1).trim());
        }
        return headers;
    }

    /** Reads a line without its end. */
    static String readLine(InputStream input) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        for (int next = input.read(); next != '\n'; next = input.read()) {
            if (next < 0) {
                throw new EOFException("The connection ended before the reply was complete");
            }
            if (line.size() == MAX_LINE) {
                throw new IOException("The reply has a too long line");
            }
            line.write(next);
        }
        String text = new String(line.toByteArray(), StandardCharsets.ISO_8859_1);
        return text.endsWith("\r") ? text.substring(0, text.length() - 1) : text;
    }

    /** The status code. */
    int status() {
        return status;
    }

    /** The first value of a header in any case, or null. */
    String header(String name) {
        return headers.get(name);
    }

    private static int parseStatus(String line) throws IOException {
        Matcher status = STATUS_LINE.matcher(line);
        if (!status.matches()) {
            throw new IOException("The reply is not HTTP/1.1");
        }
        return Integer.parseInt(status.group(1));
    }
}
