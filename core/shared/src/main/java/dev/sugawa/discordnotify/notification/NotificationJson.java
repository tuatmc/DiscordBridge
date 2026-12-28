package dev.sugawa.discordnotify.notification;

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

/** Reads the JSON of notifications strictly, and forbids mentions. */
final class NotificationJson {
    private static final Gson GSON = new Gson();
    private static final int MAX_REASON_LENGTH = 300;
    private static final Pattern LENIENT_HINT = Pattern.compile("Use JsonReader\\.\\S+ to accept malformed JSON");

    private NotificationJson() {}

    /** Invalid JSON, with a reason that users may see. */
    static final class InvalidJsonException extends Exception {
        private static final long serialVersionUID = 1L;

        /** reason is shown to users. */
        InvalidJsonException(String reason) {
            super(reason);
        }
    }

    /** Reads strictly. Comments, unquoted names, trailing content and anything but an object are errors. */
    static JsonObject parseObject(String json) throws InvalidJsonException {
        JsonElement root = readStrict(json);
        if (!root.isJsonObject()) {
            throw new InvalidJsonException("the top level must be a JSON object ({ ... }), but it is " + kindOf(root));
        }
        return root.getAsJsonObject();
    }

    /** Replaces allowed_mentions by one with an empty parse, whatever the user wrote. */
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
        String firstLine = String.valueOf(e.getMessage()).split("[\r\n]", 2)[0];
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
