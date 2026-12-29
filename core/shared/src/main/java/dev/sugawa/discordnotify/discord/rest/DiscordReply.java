package dev.sugawa.discordnotify.discord.rest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import dev.sugawa.discordnotify.net.HttpReply;
import dev.sugawa.discordnotify.util.Json;
import dev.sugawa.discordnotify.util.Texts;
import java.time.Duration;
import java.util.Optional;

/** A reply of Discord. status is 0 if there was none. retryAfter matters only for 429. */
final class DiscordReply {
    private static final int MAX_BODY_LENGTH = 500;
    private static final Duration DEFAULT_RETRY_AFTER = Duration.ofSeconds(1);

    private final int status;
    private final String description;
    private final Duration retryAfter;

    private DiscordReply(int status, String description, Duration retryAfter) {
        this.status = status;
        this.description = description;
        this.retryAfter = retryAfter;
    }

    /** A received reply. */
    static DiscordReply of(HttpReply response) {
        int status = response.status();
        return new DiscordReply(status, describe(status, response.text()), findRetryAfter(response));
    }

    /** No reply. */
    static DiscordReply unreachable(String reason) {
        return new DiscordReply(0, reason, Duration.ZERO);
    }

    /** What to log about the reply. */
    String description() {
        return description;
    }

    /** How long to wait before sending again. */
    Duration retryAfter() {
        return retryAfter;
    }

    /** Was it delivered? */
    boolean isSuccess() {
        return status / 100 == 2;
    }

    /** Was it too much? */
    boolean isRateLimited() {
        return status == 429;
    }

    /** Could sending again help? */
    boolean isTemporaryFailure() {
        return status == 0 || status / 100 == 5;
    }

    private static Duration findRetryAfter(HttpReply response) {
        return response.header("Retry-After")
                .flatMap(DiscordReply::parseSeconds)
                .orElseGet(() -> bodyRetryAfter(response.text())
                        .flatMap(DiscordReply::parseSeconds)
                        .orElse(DEFAULT_RETRY_AFTER));
    }

    private static Optional<String> bodyRetryAfter(String body) {
        try {
            JsonElement root = Json.parse(body);
            JsonElement seconds = root.isJsonObject() ? root.getAsJsonObject().get("retry_after") : null;
            return seconds != null && seconds.isJsonPrimitive() ? Optional.of(seconds.getAsString()) : Optional.empty();
        } catch (JsonParseException e) {
            return Optional.empty();
        }
    }

    private static Optional<Duration> parseSeconds(String seconds) {
        try {
            double millis = Math.ceil(Double.parseDouble(seconds) * 1000);
            return millis >= 0 ? Optional.of(Duration.ofMillis((long) millis)) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static String describe(int status, String body) {
        String text = singleLine(body);
        return text.isEmpty() ? "HTTP " + status : "HTTP " + status + " " + text;
    }

    private static String singleLine(String body) {
        String line = Texts.strip(body.replaceAll("[\\s\\p{Cntrl}]+", " "));
        return line.length() > MAX_BODY_LENGTH ? line.substring(0, MAX_BODY_LENGTH) + "..." : line;
    }
}
