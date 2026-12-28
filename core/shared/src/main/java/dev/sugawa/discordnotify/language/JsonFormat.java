package dev.sugawa.discordnotify.language;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.sugawa.discordnotify.util.Json;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** JSON language files such as ja_jp.json. */
public final class JsonFormat implements LanguageFormat {
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");

    @Override
    public List<String> fileNames(String languageCode) {
        return Collections.singletonList(languageCode + ".json");
    }

    /** Skips values that are not text, and turns %d and %f into %s like vanilla. */
    @Override
    public Map<String, String> parse(InputStream file) throws IOException {
        Map<String, String> translations = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : parseObject(file).entrySet()) {
            if (entry.getValue().isJsonPrimitive()) {
                String text = entry.getValue().getAsString();
                translations.put(entry.getKey(), NUMBER_FORMAT.matcher(text).replaceAll("%$1s"));
            }
        }
        return translations;
    }

    private static JsonObject parseObject(InputStream json) throws IOException {
        try {
            JsonElement root = Json.parse(new InputStreamReader(json, StandardCharsets.UTF_8));
            if (root.isJsonObject()) {
                return root.getAsJsonObject();
            }
        } catch (JsonParseException e) {
            throw new IOException("Invalid language file", e);
        }
        throw new IOException("Language file is not a JSON object");
    }
}
