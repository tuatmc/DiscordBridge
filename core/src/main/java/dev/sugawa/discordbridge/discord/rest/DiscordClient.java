package dev.sugawa.discordbridge.discord.rest;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** リクエストを1回だけ送り, 通信の失敗も応答として返す. */
final class DiscordClient {
    private final HttpClient http;
    private final Duration timeout;

    /** timeout は本文を読み終えるまでの上限. */
    DiscordClient(HttpClient http, Duration timeout) {
        this.http = http;
        this.timeout = timeout;
    }

    /** HttpRequest の timeout はヘッダーまでしか見ないので, 全体の時間をここで区切る. */
    DiscordReply send(HttpRequest request) throws InterruptedException {
        CompletableFuture<HttpResponse<String>> response = http.sendAsync(request, BodyHandlers.ofString());
        try {
            return DiscordReply.of(response.get(timeout.toMillis(), TimeUnit.MILLISECONDS));
        } catch (TimeoutException e) {
            return DiscordReply.unreachable("no response within " + timeout.toSeconds() + " seconds");
        } catch (ExecutionException e) {
            return DiscordReply.unreachable(describe(e.getCause()));
        } finally {
            response.cancel(true);
        }
    }

    private static String describe(Throwable cause) {
        return cause instanceof IOException
                ? cause.toString()
                : cause.getClass().getName();
    }
}
