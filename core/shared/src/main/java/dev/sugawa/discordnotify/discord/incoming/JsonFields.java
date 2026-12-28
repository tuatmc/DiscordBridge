package dev.sugawa.discordnotify.discord.incoming;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reads JSON without exceptions. Fields that are missing, null or of another type are empty. */
final class JsonFields {
    private JsonFields() {}

    /** The value if it is text. */
    static Optional<String> string(JsonObject parent, String key) {
        return primitive(parent, key).filter(JsonPrimitive::isString).map(JsonPrimitive::getAsString);
    }

    /** The value if it is a whole number. */
    static Optional<Integer> integer(JsonObject parent, String key) {
        return primitive(parent, key).filter(JsonPrimitive::isNumber).flatMap(JsonFields::wholeNumber);
    }

    /** Is the value true? */
    static boolean isTrue(JsonObject parent, String key) {
        return primitive(parent, key)
                .filter(JsonPrimitive::isBoolean)
                .map(JsonPrimitive::getAsBoolean)
                .orElse(false);
    }

    /** Is there a value other than null? */
    static boolean isPresent(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && !element.isJsonNull();
    }

    /** The value if it is an object. */
    static Optional<JsonObject> object(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? Optional.of(element.getAsJsonObject()) : Optional.empty();
    }

    /** Only the objects if the value is an array. */
    static List<JsonObject> objects(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        List<JsonObject> objects = new ArrayList<>();
        if (element != null && element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (item.isJsonObject()) {
                    objects.add(item.getAsJsonObject());
                }
            }
        }
        return objects;
    }

    private static Optional<JsonPrimitive> primitive(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonPrimitive()
                ? Optional.of(element.getAsJsonPrimitive())
                : Optional.empty();
    }

    private static Optional<Integer> wholeNumber(JsonPrimitive number) {
        double value = number.getAsDouble();
        boolean whole = value == Math.rint(value) && Math.abs(value) <= Integer.MAX_VALUE;
        return whole ? Optional.of((int) value) : Optional.empty();
    }
}
