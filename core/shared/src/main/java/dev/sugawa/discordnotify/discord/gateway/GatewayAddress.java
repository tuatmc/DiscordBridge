package dev.sugawa.discordnotify.discord.gateway;

import dev.sugawa.discordnotify.net.HttpCall;
import dev.sugawa.discordnotify.net.HttpReply;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.util.Json;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** The gateway URL. Kept until connecting to it fails. */
final class GatewayAddress {
    private final Transport transport;
    private final HttpCall request;
    private final Duration timeout;
    private volatile URI known;

    /** apiBase is the URL of the Discord API. */
    GatewayAddress(Transport transport, String userAgent, URI apiBase, Duration timeout) {
        this.transport = transport;
        this.request = HttpCall.get(URI.create(apiBase + "/gateway")).header("User-Agent", userAgent);
        this.timeout = timeout;
    }

    /** The gateway URL. Asks Discord if it is unknown. */
    CompletableFuture<URI> find() {
        URI url = known;
        return url != null ? CompletableFuture.completedFuture(url) : request();
    }

    /** Asks again next time. */
    void forget() {
        known = null;
    }

    private CompletableFuture<URI> request() {
        CompletableFuture<URI> found = new CompletableFuture<>();
        Thread thread = new Thread(() -> complete(found), "DiscordNotify-GatewayAddress");
        thread.setDaemon(true);
        thread.start();
        return found;
    }

    private void complete(CompletableFuture<URI> found) {
        try {
            found.complete(remember(transport.exchange(request, timeout)));
        } catch (Throwable error) {
            found.completeExceptionally(error);
        }
    }

    private URI remember(HttpReply reply) {
        if (reply.status() != 200) {
            throw new IllegalStateException("GET /gateway returned HTTP " + reply.status());
        }
        URI url =
                URI.create(Json.parse(reply.text()).getAsJsonObject().get("url").getAsString());
        known = url;
        return url;
    }
}
