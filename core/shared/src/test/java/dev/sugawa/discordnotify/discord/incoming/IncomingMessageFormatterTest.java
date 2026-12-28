package dev.sugawa.discordnotify.discord.incoming;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.discord.gateway.DiscordNames;
import dev.sugawa.discordnotify.util.Json;
import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class IncomingMessageFormatterTest {
    private static final Map<String, String> CHANNELS = map("20", "general", "21", "random");
    private static final DiscordNames NAMES = new DiscordNames() {
        @Override
        public Optional<String> guild(String guildId) {
            return guildId.equals("10") ? Optional.of("Guild") : Optional.empty();
        }

        @Override
        public Optional<String> channel(String channelId) {
            return Optional.ofNullable(CHANNELS.get(channelId));
        }

        @Override
        public Optional<String> role(String roleId) {
            return roleId.equals("30") ? Optional.of("Admin") : Optional.empty();
        }
    };

    @Test
    void sendsPlainMessageWithConfiguredFormat() {
        assertEquals("<alice> hi", text(message("hi"), config(true, true)));
    }

    @Test
    void skipsWhenDisabledOrOtherChannelOrSelfOrOtherType() {
        assertEquals(Optional.empty(), format(message("hi"), config(false, true)));
        assertEquals(Optional.empty(), format(message("hi").replace("\"20\"", "\"99\""), config(true, true)));
        assertEquals(Optional.empty(), format(message("hi").replace("\"1\"", "\"77\""), config(true, true), "77"));
        assertEquals(Optional.empty(), format(message("hi").replace("\"type\":0", "\"type\":7"), config(true, true)));
        assertEquals(
                Optional.of("<alice> hi"),
                format(message("hi").replace("\"type\":0", "\"type\":19"), config(true, true))
                        .map(ChatLine::text));
    }

    @Test
    void ignoresBotsAndWebhooksOnlyWhenConfigured() {
        String bot = message("hi").replace("\"username\"", "\"bot\":true,\"username\"");
        String webhook = message("hi").replace("\"type\"", "\"webhook_id\":\"5\",\"type\"");
        assertEquals(Optional.empty(), format(bot, config(true, true)));
        assertEquals(Optional.empty(), format(webhook, config(true, true)));
        assertTrue(format(bot, config(true, false)).isPresent());
        assertTrue(format(webhook, config(true, false)).isPresent());
        assertEquals(Optional.empty(), format(bot.replace("\"1\"", "\"77\""), config(true, false), "77"));
    }

    @Test
    void usesNickThenGlobalNameThenUsername() {
        String withNick = message("hi").replace("\"type\"", "\"member\":{\"nick\":\"Nick\"},\"type\"");
        assertEquals("<Nick> hi", text(withNick, config(true, true)));
        String globalOnly = message("hi").replace("\"username\"", "\"global_name\":\"Global\",\"username\"");
        assertEquals("<Global> hi", text(globalOnly, config(true, true)));
        String nothing = message("hi").replace("\"username\":\"alice\"", "\"username\":null");
        assertEquals("<unknown> hi", text(nothing, config(true, true)));
    }

    @Test
    void replacesMarkupWithNames() {
        String content = "<@2> <@!2> <#20> <@&30> <:smile:5> <a:wave:6> </roll dice:7> </คำสั่ง:8> <@9> <#99>";
        String mentions = ",\"mentions\":[{\"id\":\"2\",\"username\":\"bob\",\"member\":{\"nick\":\"Bobby\"}}]";
        String json = message(content).replace("\"type\"", "\"x\":0" + mentions + ",\"type\"");
        assertEquals(
                "<alice> @Bobby @Bobby #general @Admin :smile: :wave: /roll dice /คำสั่ง <@9> <#99>",
                text(json, config(true, true)));
    }

    @Test
    void replacesTimestampsAndChannelLinks() {
        String content = "<t:1618953630> <t:1618953630:t> <t:1618953630:D> <t:99999999999999:R>"
                + " https://discord.com/channels/10/20/30 https://discord.com/channels/11/21 https://discord.com/channels/11/22";
        assertEquals(
                "<alice> 2021-04-20 21:20 UTC 2021-04-20 21:20 UTC 2021-04-20 21:20 UTC <t:99999999999999:R>"
                        + " Guild > #general 11 > #random https://discord.com/channels/11/22",
                text(message(content), config(true, true)));
    }

    @Test
    void neverReplacesTwiceOrInterpretsNames() {
        String mentions = ",\"mentions\":[{\"id\":\"2\",\"username\":\"<@3>${message}\\n§c\"},"
                + "{\"id\":\"3\",\"username\":\"evil\"}]";
        String json = message("<@2> §a${displayName}\r\nx").replace("\"type\"", "\"x\":0" + mentions + ",\"type\"");
        assertEquals("<alice> @<@3>${message} c a${displayName} x", text(json, config(true, true)));
        String name = message("hi").replace("alice", "${message}§\\n<@2>");
        assertEquals("<${message} <@2>> hi", text(name, config(true, true)));
    }

    @Test
    void removesBidirectionalControlsButKeepsJoiner() {
        String content = "a\u202Eb\u2066c\u200Ed\u061Ce\u200Df";
        assertEquals("<alice> abcde\u200Df", text(message(content), config(true, true)));
    }

    @Test
    void keepsSectionSignInFormat() {
        assertEquals("§6alice: hi", text(message("hi"), config(true, true, "§6${displayName}: ${message}")));
    }

    @Test
    void truncatesAt256CodePointsWithoutSplittingEmoji() {
        String emoji = "😀";
        String text = text(message(repeat(emoji, 300)), config(true, true));
        assertEquals("<alice> " + repeat(emoji, 256) + "…", text);
        assertEquals("<alice> " + repeat("a", 256), text(message(repeat("a", 256)), config(true, true)));
    }

    @Test
    void skipsEmptyMessageAndKeepsAttachmentOnly() {
        assertEquals(Optional.empty(), format(message("§\n"), config(true, true)));
        String attachments = "\"attachments\":[{\"filename\":\"a§.png\\n\",\"url\":\"https://cdn.example/a.png\"},"
                + "{\"filename\":\"bad\",\"url\":\"ht tp://\"},{\"filename\":1,\"url\":null},5,"
                + "{\"filename\":\"js\",\"url\":\"javascript:alert(1)\"}]";
        String json = message("").replace("\"type\"", attachments + ",\"type\"");
        ChatLine line = format(json, config(true, true)).get();
        assertEquals(
                Collections.singletonList(new ChatLine.Attachment("a.png ", URI.create("https://cdn.example/a.png"))),
                line.attachments());
    }

    @Test
    void survivesWrongTypes() {
        assertEquals(Optional.empty(), format("{}", config(true, true)));
        assertEquals(Optional.empty(), format("{\"channel_id\":20,\"author\":[],\"type\":\"0\"}", config(true, true)));
        String json = "{\"channel_id\":\"20\",\"type\":0,\"content\":5,\"mentions\":\"x\",\"member\":3,"
                + "\"attachments\":{},\"author\":{\"id\":1,\"username\":[]}}";
        assertEquals(Optional.empty(), format(json, config(true, true)));
    }

    @Test
    void staysFastOnHugeInput() {
        String content = repeat("<", 1_000_000) + "</" + repeat("a", 100_000) + "<@" + repeat("1", 100_000);
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> format(message(content), config(true, true)));
    }

    private static String text(String json, ConfigValues config) {
        return format(json, config).get().text();
    }

    private static Optional<ChatLine> format(String json, ConfigValues config) {
        return format(json, config, "999");
    }

    private static Optional<ChatLine> format(String json, ConfigValues config, String selfId) {
        return IncomingMessageFormatter.format(Json.parse(json).getAsJsonObject(), selfId, NAMES, config);
    }

    private static String message(String content) {
        JsonObject message = new JsonObject();
        message.addProperty("content", content);
        String escaped = message.get("content").toString();
        return "{\"channel_id\":\"20\",\"type\":0,\"content\":" + escaped
                + ",\"author\":{\"id\":\"1\",\"username\":\"alice\"}}";
    }

    private static ConfigValues config(boolean enabled, boolean ignoreBot) {
        return config(enabled, ignoreBot, "<${displayName}> ${message}");
    }

    private static ConfigValues config(boolean enabled, boolean ignoreBot, String format) {
        Map<List<String>, Object> values = map(
                path(ConfigItems.CHANNEL_ID), "20",
                path(ConfigItems.DISCORD_CHAT_ENABLED), enabled,
                path(ConfigItems.IGNORE_BOT), ignoreBot,
                path(ConfigItems.DISCORD_CHAT_FORMAT), format);
        return ConfigValues.read(values::get);
    }

    private static List<String> path(ConfigItem<?> item) {
        return item.path();
    }
}
