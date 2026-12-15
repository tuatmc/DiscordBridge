package dev.sugawa.discordbridge.discord.incoming;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 項目が無い, null, 型が違うときに例外にせず空を返すJSONの読み取り. */
final class JsonFields {
    private JsonFields() {}

    /** 値が文字列なら返す. */
    static Optional<String> string(JsonObject parent, String key) {
        return primitive(parent, key).filter(JsonPrimitive::isString).map(JsonPrimitive::getAsString);
    }

    /** 値が整数の数値なら返す. */
    static Optional<Integer> integer(JsonObject parent, String key) {
        return primitive(parent, key).filter(JsonPrimitive::isNumber).flatMap(JsonFields::wholeNumber);
    }

    /** 値が真偽値のtrueか. */
    static boolean isTrue(JsonObject parent, String key) {
        return primitive(parent, key)
                .filter(JsonPrimitive::isBoolean)
                .map(JsonPrimitive::getAsBoolean)
                .orElse(false);
    }

    /** 値がnullでなく存在するか. */
    static boolean isPresent(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && !element.isJsonNull();
    }

    /** 値がオブジェクトなら返す. */
    static Optional<JsonObject> object(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? Optional.of(element.getAsJsonObject()) : Optional.empty();
    }

    /** 値が配列なら, オブジェクトの要素だけを返す. */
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
