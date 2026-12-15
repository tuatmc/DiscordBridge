package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Gatewayの接続先. 一度得たら, つながらなくなるまで使い回す. */
final class GatewayAddress {
    private static final String USER_AGENT = "DiscordBot (java.net.http, 10)";

    private final HttpClient http;
    private final HttpRequest request;
    private volatile URI known;

    /** apiBaseはDiscordのAPIのURL. */
    GatewayAddress(HttpClient http, URI apiBase, Duration timeout) {
        this.http = http;
        this.request = HttpRequest.newBuilder(URI.create(apiBase + "/gateway"))
                .header("User-Agent", USER_AGENT)
                .timeout(timeout)
                .build();
    }

    /** 接続先のURL. 知らなければDiscordから得る. */
    CompletableFuture<URI> find() {
        URI url = known;
        return url != null
                ? CompletableFuture.completedFuture(url)
                : http.sendAsync(request, BodyHandlers.ofString()).thenApply(this::remember);
    }

    /** 次は得直す. */
    void forget() {
        known = null;
    }

    private URI remember(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new IllegalStateException("GET /gateway returned HTTP " + response.statusCode());
        }
        URI url = URI.create(JsonParser.parseString(response.body())
                .getAsJsonObject()
                .get("url")
                .getAsString());
        known = url;
        return url;
    }
}
