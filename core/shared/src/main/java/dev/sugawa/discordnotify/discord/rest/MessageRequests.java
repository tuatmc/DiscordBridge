package dev.sugawa.discordnotify.discord.rest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.sugawa.discordnotify.net.HttpCall;
import dev.sugawa.discordnotify.util.Json;
import java.net.URI;
import java.util.UUID;
import java.util.regex.Pattern;

/** Turns messages into Create Message requests. */
final class MessageRequests {
    private static final Pattern TOKEN = Pattern.compile("[!-~]+");
    private static final Pattern CHANNEL_ID = Pattern.compile("[0-9]{1,20}");
    private static final int NONCE_LENGTH = 25;

    private final String userAgent;
    private final URI apiBase;

    /** apiBase is the URL of the Discord API. */
    MessageRequests(String userAgent, URI apiBase) {
        this.userAgent = userAgent;
        this.apiBase = apiBase;
    }

    /** Checks the hand-written destination before it becomes a header, so that no exception quotes the token. */
    HttpCall create(OutgoingMessage message) throws InvalidMessageException {
        DiscordTarget target = message.target();
        if (!TOKEN.matcher(target.botToken()).matches()) {
            throw new InvalidMessageException("bot_token contains characters that are not allowed");
        }
        if (!CHANNEL_ID.matcher(target.channelId()).matches()) {
            throw new InvalidMessageException("channel_id is not a number");
        }
        return HttpCall.post(
                        URI.create(apiBase + "/channels/" + target.channelId() + "/messages"), addNonce(message.json()))
                .header("Authorization", "Bot " + target.botToken())
                .header("Content-Type", "application/json")
                .header("User-Agent", userAgent);
    }

    /** Replaces a nonce written by the user, because a fixed one makes other messages look like duplicates. */
    private static String addNonce(String json) throws InvalidMessageException {
        JsonObject body = parseObject(json);
        body.addProperty("nonce", createNonce());
        body.addProperty("enforce_nonce", true);
        return body.toString();
    }

    private static String createNonce() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, NONCE_LENGTH);
    }

    private static JsonObject parseObject(String json) throws InvalidMessageException {
        try {
            JsonElement root = Json.parse(json);
            if (root.isJsonObject()) {
                return root.getAsJsonObject();
            }
        } catch (JsonParseException e) {
            throw new InvalidMessageException("the message is not valid JSON");
        }
        throw new InvalidMessageException("the message is not a JSON object");
    }
}
