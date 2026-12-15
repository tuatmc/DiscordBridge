package dev.sugawa.discordbridge.notification;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** Discordの文字数の上限に収める. 上限を超えるとメッセージ全体が400で拒否されるため. */
final class DiscordLimits {
    private static final int CONTENT = 2000;
    private static final int TITLE = 256;
    private static final int DESCRIPTION = 4096;
    private static final int AUTHOR_NAME = 256;
    private static final int FOOTER_TEXT = 2048;
    private static final int FIELD_NAME = 256;
    private static final int FIELD_VALUE = 1024;
    private static final String ELLIPSIS = "…";

    private DiscordLimits() {}

    /** content, embedsの各文字列を上限に収める. 超えた分は「…」にする. */
    static void truncate(JsonObject message) {
        truncateString(message, "content", CONTENT);
        for (JsonObject embed : objects(message.get("embeds"))) {
            truncateEmbed(embed);
        }
    }

    private static void truncateEmbed(JsonObject embed) {
        truncateString(embed, "title", TITLE);
        truncateString(embed, "description", DESCRIPTION);
        truncateString(child(embed, "author"), "name", AUTHOR_NAME);
        truncateString(child(embed, "footer"), "text", FOOTER_TEXT);
        for (JsonObject field : objects(embed.get("fields"))) {
            truncateString(field, "name", FIELD_NAME);
            truncateString(field, "value", FIELD_VALUE);
        }
    }

    private static void truncateString(JsonObject parent, String key, int limit) {
        if (parent == null || !parent.has(key)) {
            return;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            parent.addProperty(key, shorten(value.getAsString(), limit));
        }
    }

    /** limitはUTF-16の単位数. コードポイントで数えるより厳しいので, どちらで数えられても収まる. */
    static String shorten(String text, int limit) {
        if (text.length() <= limit) {
            return text;
        }
        int end = limit - ELLIPSIS.length();
        if (Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end) + ELLIPSIS;
    }

    private static JsonObject child(JsonObject parent, String key) {
        JsonElement value = parent.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : null;
    }

    private static Iterable<JsonObject> objects(JsonElement element) {
        List<JsonObject> objects = new ArrayList<>();
        if (element != null && element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (JsonElement item : array) {
                if (item.isJsonObject()) {
                    objects.add(item.getAsJsonObject());
                }
            }
        }
        return objects;
    }
}
