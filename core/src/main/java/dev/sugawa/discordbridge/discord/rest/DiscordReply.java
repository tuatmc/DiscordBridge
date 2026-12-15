package dev.sugawa.discordbridge.discord.rest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/** Discordの応答. 届かなければ status は0. retryAfter は429のときだけ意味を持つ. */
record DiscordReply(int status, String description, Duration retryAfter) {
    private static final int MAX_BODY_LENGTH = 500;
    private static final Duration DEFAULT_RETRY_AFTER = Duration.ofSeconds(1);

    /** 受け取った応答. */
    static DiscordReply of(HttpResponse<String> response) {
        int status = response.statusCode();
        return new DiscordReply(status, describe(status, response.body()), findRetryAfter(response));
    }

    /** 応答を得られなかった. */
    static DiscordReply unreachable(String reason) {
        return new DiscordReply(0, reason, Duration.ZERO);
    }

    /** 届いたか. */
    boolean isSuccess() {
        return status / 100 == 2;
    }

    /** 送りすぎか. */
    boolean isRateLimited() {
        return status == 429;
    }

    /** 送り直せば届きうる失敗か. */
    boolean isTemporaryFailure() {
        return status == 0 || status / 100 == 5;
    }

    private static Duration findRetryAfter(HttpResponse<String> response) {
        return response.headers()
                .firstValue("Retry-After")
                .flatMap(DiscordReply::parseSeconds)
                .or(() -> bodyRetryAfter(response.body()).flatMap(DiscordReply::parseSeconds))
                .orElse(DEFAULT_RETRY_AFTER);
    }

    private static Optional<String> bodyRetryAfter(String body) {
        try {
            if (JsonParser.parseString(body) instanceof JsonObject object
                    && object.get("retry_after") instanceof JsonPrimitive seconds) {
                return Optional.of(seconds.getAsString());
            }
            return Optional.empty();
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
        String line = body.replaceAll("[\\s\\p{Cntrl}]+", " ").strip();
        return line.length() > MAX_BODY_LENGTH ? line.substring(0, MAX_BODY_LENGTH) + "..." : line;
    }
}
