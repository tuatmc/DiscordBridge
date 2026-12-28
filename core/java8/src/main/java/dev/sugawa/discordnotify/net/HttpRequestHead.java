package dev.sugawa.discordnotify.net;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;

/** The request line and headers of a request. */
final class HttpRequestHead {
    private static final Pattern HEADER_VALUE = Pattern.compile("[ -~]*");

    private final StringBuilder lines = new StringBuilder();

    /** Starts with the request line and the host. */
    HttpRequestHead(String method, URI url) {
        lines.append(method).append(' ').append(target(url)).append(" HTTP/1.1\r\n");
        header("Host", url.getPort() < 0 ? url.getHost() : url.getHost() + ":" + url.getPort());
    }

    /** Adds a header. The exception does not quote the value, because it can be the token. */
    HttpRequestHead header(String name, String value) {
        if (!HEADER_VALUE.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid characters in the header " + name);
        }
        lines.append(name).append(": ").append(value).append("\r\n");
        return this;
    }

    /** Adds headers. */
    HttpRequestHead headers(Map<String, String> headers) {
        headers.forEach(this::header);
        return this;
    }

    /** The bytes to send, with the empty line at the end. */
    byte[] bytes() {
        return (lines + "\r\n").getBytes(StandardCharsets.US_ASCII);
    }

    private static String target(URI url) {
        String path = url.getRawPath().isEmpty() ? "/" : url.getRawPath();
        return url.getRawQuery() == null ? path : path + "?" + url.getRawQuery();
    }
}
