package dev.sugawa.discordnotify.net;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** An HTTP request. Immutable. POST if it has a body, else GET. */
public final class HttpCall {
    private final URI url;
    private final Map<String, String> headers;
    private final byte[] body;

    private HttpCall(URI url, Map<String, String> headers, byte[] body) {
        this.url = url;
        this.headers = headers;
        this.body = body;
    }

    /** A GET without headers. */
    public static HttpCall get(URI url) {
        return new HttpCall(url, Collections.emptyMap(), null);
    }

    /** A POST of UTF-8 text. */
    public static HttpCall post(URI url, String body) {
        return new HttpCall(url, Collections.emptyMap(), body.getBytes(StandardCharsets.UTF_8));
    }

    /** A copy with one more header. */
    public HttpCall header(String name, String value) {
        Map<String, String> added = new LinkedHashMap<>(headers);
        added.put(name, value);
        return new HttpCall(url, Collections.unmodifiableMap(added), body);
    }

    /** The URL. */
    public URI url() {
        return url;
    }

    /** The headers. */
    public Map<String, String> headers() {
        return headers;
    }

    /** The body. Empty for GET. */
    public Optional<byte[]> body() {
        return Optional.ofNullable(body);
    }
}
