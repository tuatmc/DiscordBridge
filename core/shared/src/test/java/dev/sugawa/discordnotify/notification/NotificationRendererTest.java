package dev.sugawa.discordnotify.notification;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import dev.sugawa.discordnotify.discord.rest.DiscordTarget;
import dev.sugawa.discordnotify.util.Json;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class NotificationRendererTest {
    private static final DiscordTarget TARGET = new DiscordTarget("token", "1");

    private static Optional<JsonObject> render(String json, Map<String, String> variables) {
        Map<List<String>, Object> lookup =
                map(ConfigItems.json(NotificationType.CHAT).path(), json);
        ConfigValues config = ConfigValues.read(lookup::get);
        return NotificationRenderer.render(config, NotificationType.CHAT, TARGET, variables)
                .map(message -> Json.parse(message.json()).getAsJsonObject());
    }

    private static JsonObject firstEmbed(JsonObject message) {
        return message.getAsJsonArray("embeds").get(0).getAsJsonObject();
    }

    @Test
    void doesNothingWhenDisabled() {
        Map<List<String>, Object> lookup =
                map(ConfigItems.enabled(NotificationType.CHAT).path(), false);
        ConfigValues config = ConfigValues.read(lookup::get);
        assertFalse(NotificationRenderer.render(config, NotificationType.CHAT, TARGET, Collections.emptyMap())
                .isPresent());
    }

    @Test
    void keepsHostileValuesAsPlainText() {
        String message = "\"quote\" \\ back\nline 😀 ${displayName} ${message} </script>";
        Map<String, String> variables = map("displayName", "Steve\"", "message", message);
        JsonObject embed = firstEmbed(render(
                        "{\"embeds\":[{\"description\":\"${message}\"," + "\"author\":{\"name\":\"${displayName}\"}}]}",
                        variables)
                .get());
        assertEquals(message, embed.get("description").getAsString());
        assertEquals("Steve\"", embed.getAsJsonObject("author").get("name").getAsString());
    }

    @Test
    void replacesAnyAllowedMentions() {
        String json = "{\"content\":\"@everyone\",\"allowed_mentions\":"
                + "{\"parse\":[\"everyone\"],\"users\":[\"1\"],\"roles\":[\"2\"]}}";
        JsonObject message = render(json, Collections.emptyMap()).get();
        JsonObject expected = new JsonObject();
        expected.add("parse", new JsonArray());
        assertEquals(expected, message.get("allowed_mentions"));
        assertEquals("@everyone", message.get("content").getAsString());
        assertTrue(
                render("{\"allowed_mentions\":5}", Collections.emptyMap()).get().has("allowed_mentions"));
    }

    @Test
    void rejectsJsonThatDiscordWouldNotAccept() {
        List<String> invalid = Arrays.asList(
                "",
                "[]",
                "null",
                "\"text\"",
                "{'content':'a'}",
                "{content:\"a\"}",
                "{\"content\":\"a\",}",
                "{\"content\":NaN}",
                "{\"content\":\"a\"} {\"content\":\"b\"}",
                "{\"content\":\"a\"} x",
                "{\"content\":\"a\"",
                "// comment\n{\"content\":\"a\"}");
        for (String json : invalid) {
            assertFalse(render(json, Collections.emptyMap()).isPresent(), () -> "accepted: " + json);
        }
    }

    @Test
    void reasonIsOneLineWithoutGsonAdvice() {
        for (String json : Arrays.asList("{'a':1}", "{\"a\":\"b\"} x", "{\"a\":\"b\",}", "{\"a\":")) {
            String reason = assertThrows(
                            NotificationJson.InvalidJsonException.class, () -> NotificationJson.parseObject(json))
                    .getMessage();
            assertTrue(reason.matches(".* at line \\d+ column \\d+.*"), reason);
            assertFalse(reason.contains("JsonReader") || reason.contains("http") || reason.contains("\n"), reason);
        }
    }

    @Test
    void shortensTextOverDiscordLimits() {
        String emojiStart = repeat("a", 255) + "😀";
        Map<String, String> variables = map("long", repeat("x", 5000), "emoji", emojiStart);
        JsonObject message = render(
                        "{\"content\":\"${long}\",\"embeds\":[{\"description\":\"${long}\","
                                + "\"author\":{\"name\":\"${emoji}\"},\"fields\":[{\"name\":\"n\",\"value\":\"${long}\"}]}]}",
                        variables)
                .get();
        JsonObject embed = firstEmbed(message);
        assertEquals(2000, message.get("content").getAsString().length());
        assertEquals(4096, embed.get("description").getAsString().length());
        assertEquals(
                1024,
                embed.getAsJsonArray("fields")
                        .get(0)
                        .getAsJsonObject()
                        .get("value")
                        .getAsString()
                        .length());
        String authorName = embed.getAsJsonObject("author").get("name").getAsString();
        assertEquals(repeat("a", 255) + "…", authorName);
        assertFalse(render("{\"content\":\"${long}\"}", map("long", "short"))
                .get()
                .get("content")
                .getAsString()
                .endsWith("…"));
    }

    @Test
    void buildsAvatarUrlFromProfileName() {
        Map<String, String> variables = NotificationRenderer.playerVariables(new PlayerInfo(".Steve Smith/あ", "x"));
        assertEquals("https://api.mcheads.org/head/.Steve%20Smith%2F%E3%81%82", variables.get("avatarUrl"));
        assertEquals("x", variables.get("displayName"));
    }
}
