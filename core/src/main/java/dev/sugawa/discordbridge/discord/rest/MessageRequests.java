package dev.sugawa.discordbridge.discord.rest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.util.UUID;
import java.util.regex.Pattern;

/** メッセージを Create Message のリクエストにする. */
final class MessageRequests {
    private static final String USER_AGENT = "DiscordBot (https://github.com/tuatmc/DiscordBridge, 0.1.0)";
    private static final Pattern TOKEN = Pattern.compile("[!-~]+");
    private static final Pattern CHANNEL_ID = Pattern.compile("[0-9]{1,20}");
    private static final int NONCE_LENGTH = 25;

    private final URI apiBase;

    /** apiBase はDiscordのAPIのURL. */
    MessageRequests(URI apiBase) {
        this.apiBase = apiBase;
    }

    /** 宛先の値は手で書かれるので, HttpRequest に渡す前に調べる. HttpRequest の例外の文にはトークンが入る. */
    HttpRequest create(OutgoingMessage message) throws InvalidMessageException {
        DiscordTarget target = message.target();
        if (!TOKEN.matcher(target.botToken()).matches()) {
            throw new InvalidMessageException("bot_token contains characters that are not allowed");
        }
        if (!CHANNEL_ID.matcher(target.channelId()).matches()) {
            throw new InvalidMessageException("channel_id is not a number");
        }
        return HttpRequest.newBuilder(URI.create(apiBase + "/channels/" + target.channelId() + "/messages"))
                .header("Authorization", "Bot " + target.botToken())
                .header("Content-Type", "application/json")
                .header("User-Agent", USER_AGENT)
                .POST(BodyPublishers.ofString(addNonce(message.json())))
                .build();
    }

    /** 利用者が書いた固定の nonce は, 別のメッセージを重複とみなさせるので上書きする. */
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
            JsonElement root = JsonParser.parseString(json);
            if (root.isJsonObject()) {
                return root.getAsJsonObject();
            }
        } catch (JsonParseException e) {
            throw new InvalidMessageException("the message is not valid JSON");
        }
        throw new InvalidMessageException("the message is not a JSON object");
    }
}
