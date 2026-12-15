package dev.sugawa.discordbridge.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import dev.sugawa.discordbridge.text.Placeholders;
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
    void defaultJsonStaysValidAfterExpansion(NotificationType type) {
        String json = Placeholders.expandJson(ConfigItems.json(type).defaultValue(), VARIABLES);
        JsonReader reader = new JsonReader(new StringReader(json));
        reader.setStrictness(Strictness.STRICT);
        JsonObject message = JsonParser.parseReader(reader).getAsJsonObject();
        assertEquals(1, message.getAsJsonArray("embeds").size());
        assertFalse(json.replace("${message}", "").contains("${"));
    }
}
