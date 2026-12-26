package dev.sugawa.discordbridge.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import dev.sugawa.discordbridge.text.Placeholders;
import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ConfigItemsTest {
    private static final String HOSTILE = "\"},\\\n${message}";
    private static final Map<String, String> VARIABLES = Map.of(
            "displayName", HOSTILE,
            "avatarUrl", "https://example.com/a",
            "message", HOSTILE,
            "advancementTitle", HOSTILE,
            "deathMessage", HOSTILE);

    @ParameterizedTest
    @EnumSource
    void defaultJsonStaysValidAfterExpansion(NotificationType type) throws IOException {
        String json = Placeholders.expandJson(ConfigItems.json(type).defaultValue(), VARIABLES);
        JsonReader reader = new JsonReader(new StringReader(json));
        reader.setLenient(false);
        JsonObject message =
                new Gson().getAdapter(JsonElement.class).read(reader).getAsJsonObject();
        assertEquals(JsonToken.END_DOCUMENT, reader.peek());
        assertEquals(1, message.getAsJsonArray("embeds").size());
        assertFalse(json.replace("${message}", "").contains("${"));
    }
}
