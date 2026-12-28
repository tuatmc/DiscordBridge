package dev.sugawa.discordnotify.net;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Connections with java.net.http. */
final class JdkTransport implements Transport {
    private static final int PROXY_AUTHENTICATION_REQUIRED = 407;

    private final HttpClient http = HttpClient.newHttpClient();

    /** Limits the whole exchange here, because the timeout of HttpRequest ends with the headers. */
    @Override
    public HttpReply exchange(HttpCall call, Duration timeout) throws IOException, InterruptedException {
        CompletableFuture<HttpResponse<byte[]>> exchange = http.sendAsync(request(call), BodyHandlers.ofByteArray());
        try {
            return reply(exchange.get(timeout.toMillis(), TimeUnit.MILLISECONDS));
        } catch (TimeoutException e) {
            throw new SocketTimeoutException("no response within " + timeout.toMillis() + " ms");
        } catch (ExecutionException e) {
            throw ioException(e.getCause());
        } finally {
            exchange.cancel(true);
        }
    }

    @Override
    public void connect(URI url, Duration timeout, WebSocketEvents events) {
        JdkWebSocket socket = new JdkWebSocket(events);
        http.newWebSocketBuilder()
                .connectTimeout(timeout)
                .buildAsync(url, socket)
                .whenComplete((opened, error) -> socket.failIfPresent(error));
    }

    private static HttpRequest request(HttpCall call) {
        HttpRequest.Builder request = HttpRequest.newBuilder(call.url());
        call.headers().forEach(request::header);
        call.body().ifPresent(body -> request.POST(BodyPublishers.ofByteArray(body)));
        return request.build();
    }

    /** HttpClient returns the 407 of a proxy as if it came from the server. */
    private static HttpReply reply(HttpResponse<byte[]> response) throws IOException {
        if (response.statusCode() == PROXY_AUTHENTICATION_REQUIRED) {
            throw new IOException("The proxy requires authentication");
        }
        return new HttpReply(
                response.statusCode(),
                name -> response.headers().firstValue(name).orElse(null),
                response.body());
    }

    /** Leaves out the message of unexpected exceptions, because it can contain a header with the token. */
    private static IOException ioException(Throwable cause) {
        return cause instanceof IOException expected
                ? expected
                : new IOException(cause.getClass().getName(), cause);
    }
}
