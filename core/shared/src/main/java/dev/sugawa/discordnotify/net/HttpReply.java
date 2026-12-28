package dev.sugawa.discordnotify.net;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.Function;

/** An HTTP reply that was read completely. */
public final class HttpReply {
    private final int status;
    private final Function<String, String> headers;
    private final byte[] body;

    /** headers returns the first value for a name in any case, or null. */
    public HttpReply(int status, Function<String, String> headers, byte[] body) {
        this.status = status;
        this.headers = headers;
        this.body = body;
    }

    /** The status code. */
    public int status() {
        return status;
    }

    /** The first value of a header. The case of the name does not matter. */
    public Optional<String> header(String name) {
        return Optional.ofNullable(headers.apply(name));
    }

    /** The body. */
    public byte[] body() {
        return body;
    }

    /** The body as UTF-8. */
    public String text() {
        return new String(body, StandardCharsets.UTF_8);
    }
}
