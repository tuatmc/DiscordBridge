package dev.sugawa.discordbridge.notification;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.StringReader;
import java.util.regex.Pattern;

/** 通知のjsonの厳密な読み込みと, メンションの禁止. */
final class NotificationJson {
    private static final Gson GSON = new Gson();
    private static final int MAX_REASON_LENGTH = 300;
    private static final Pattern LENIENT_HINT = Pattern.compile("Use JsonReader\\.\\S+ to accept malformed JSON");

    private NotificationJson() {}

    /** 利用者に見せてよい理由を持つ, jsonの誤り. */
    static final class InvalidJsonException extends Exception {
        private static final long serialVersionUID = 1L;

        /** reasonは利用者に見せる誤りの理由. */
        InvalidJsonException(String reason) {
            super(reason);
        }
    }

    /** jsonを厳密に読む. コメント, 引用符の無い名前, 末尾の余分な内容, オブジェクト以外は誤りにする. */
    static JsonObject parseObject(String json) throws InvalidJsonException {
        JsonElement root = readStrict(json);
        if (!root.isJsonObject()) {
            throw new InvalidJsonException("the top level must be a JSON object ({ ... }), but it is " + kindOf(root));
        }
        return root.getAsJsonObject();
    }

    /** allowed_mentionsを, 利用者の指定に関わらずparseが空のものに置き換える. */
    static void forbidMentions(JsonObject message) {
        JsonObject allowedMentions = new JsonObject();
        allowedMentions.add("parse", new JsonArray());
        message.add("allowed_mentions", allowedMentions);
    }

    private static JsonElement readStrict(String json) throws InvalidJsonException {
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.setLenient(false);
            JsonElement root = GSON.getAdapter(JsonElement.class).read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new InvalidJsonException("unexpected content after the JSON object");
            }
            return root;
        } catch (IOException | JsonParseException e) {
            throw new InvalidJsonException(readableReason(e));
        }
    }

    private static String readableReason(Exception e) {
        String firstLine = String.valueOf(e.getMessage()).lines().findFirst().orElse("");
        String reason = LENIENT_HINT.matcher(firstLine).replaceAll("Malformed JSON");
        return reason.length() <= MAX_REASON_LENGTH ? reason : reason.substring(0, MAX_REASON_LENGTH) + "...";
    }

    private static String kindOf(JsonElement element) {
        if (element.isJsonArray()) {
            return "an array";
        }
        return element.isJsonNull() ? "null" : "a value";
    }
}
