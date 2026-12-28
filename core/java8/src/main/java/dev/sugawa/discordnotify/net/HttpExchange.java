package dev.sugawa.discordnotify.net;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** One HTTP/1.1 request and its reply. The connection is not used again. */
final class HttpExchange {
    private static final byte[] NO_BODY = {};

    private HttpExchange() {}

    /** Sends the request once and reads the whole reply. */
    static HttpReply run(Connection connection, HttpCall call) throws IOException {
        connection.write(request(call));
        HttpHead head = HttpHead.read(connection.input());
        return new HttpReply(head.status(), head::header, HttpBody.read(head, connection.input()));
    }

    private static byte[] request(HttpCall call) throws IOException {
        byte[] body = call.body().orElse(NO_BODY);
        boolean isPost = call.body().isPresent();
        HttpRequestHead head = new HttpRequestHead(isPost ? "POST" : "GET", call.url())
                .header("Connection", "close")
                .headers(call.headers());
        if (isPost) {
            head.header("Content-Length", Integer.toString(body.length));
        }
        ByteArrayOutputStream request = new ByteArrayOutputStream();
        request.write(head.bytes());
        request.write(body);
        return request.toByteArray();
    }
}
