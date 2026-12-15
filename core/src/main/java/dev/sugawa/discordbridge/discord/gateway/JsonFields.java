package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

/** 欠けた項目やnullがあるJSONの読み取り. */
final class JsonFields {
    private JsonFields() {}

    /** 文字列の項目. 無いかnullなら空. */
    static Optional<String> text(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? Optional.of(value.getAsString()) : Optional.empty();
    }

    /** 真偽値の項目. 無ければfalse. */
    static boolean flag(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsBoolean();
    }

    /** オブジェクトの項目. 無ければ空のオブジェクト. */
    static JsonObject object(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : new JsonObject();
    }

    /** オブジェクトの配列の項目. 無ければ空. */
    static List<JsonObject> objects(JsonObject object, String key) {
        JsonElement value = object.get(key);
        JsonArray array = value != null && value.isJsonArray() ? value.getAsJsonArray() : new JsonArray();
        return StreamSupport.stream(array.spliterator(), false)
                .filter(JsonElement::isJsonObject)
                .map(JsonElement::getAsJsonObject)
                .toList();
    }
}
