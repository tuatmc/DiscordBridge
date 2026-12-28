package dev.sugawa.discordnotify.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;

/** Reads JSON in a way that every Gson supports. The static methods of JsonParser exist only since 2.8.6. */
@SuppressWarnings("deprecation")
public final class Json {
    private Json() {}

    /** Reads text. */
    public static JsonElement parse(String json) {
        return new JsonParser().parse(json);
    }

    /** Reads to the end. */
    public static JsonElement parse(Reader json) {
        return new JsonParser().parse(json);
    }
}
