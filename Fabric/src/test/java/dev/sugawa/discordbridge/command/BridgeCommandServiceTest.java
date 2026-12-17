package dev.sugawa.discordbridge.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BridgeCommandServiceTest {
    private static final String TOKEN = "MTIzNDU2Nzg5.Gab-c_.secretsecret";
    private static final String CHANNEL = "123456789012345678";

    private final FakeBridgeControl control = new FakeBridgeControl();
    private final CommandService commands = new BridgeCommandService(control);

    @Test
    void helpListsEveryCommand() {
        List<String> usages = commands.help().lines().stream()
                .skip(1)
                .map(line -> line.substring(0, line.indexOf(" - ")))
                .toList();
        assertEquals(
                List.of(
                        "discordbridge help",
                        "discordbridge help <command>",
                        "discordbridge language <language>",
                        "discordbridge bottoken set <token>",
                        "discordbridge bottoken remove",
                        "discordbridge channel set <channel_id>",
                        "discordbridge channel get",
                        "discordbridge channel remove",
                        "discordbridge reload",
                        "discordbridge message <type> [enable|disable]"),
                usages);
    }

    @Test
    void helpDescribesEveryTopicAndMessageType() {
        assertTrue(commands.helpTopics().stream()
                .allMatch(topic -> commands.help(topic).success()));
        String message = String.join("\n", commands.help("message").lines());
        assertTrue(commands.messageTypes().stream().allMatch(type -> message.contains("\n  " + type + " - ")));
        assertFalse(commands.help("unknown").success());
    }

    @Test
    void stripsAndSavesValidInput() {
        assertTrue(commands.setLanguage(" ja-JP ").success());
        assertTrue(commands.setChannel(" " + CHANNEL + " ").success());
        assertHidesToken(commands.setBotToken(" " + TOKEN + "\n"), true);
        assertEquals("ja-JP", saved(ConfigItems.LANGUAGE));
        assertEquals(CHANNEL, saved(ConfigItems.CHANNEL_ID));
        assertEquals(TOKEN, saved(ConfigItems.BOT_TOKEN));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "../ja", "ja JP", "日本語"})
    void rejectsInvalidLanguage(String language) {
        assertRejected(commands.setLanguage(language));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "general", "<#" + CHANNEL + ">", "1234", "１２３４５６７８９０１２３４５６７８"})
    void rejectsInvalidChannel(String channelId) {
        assertRejected(commands.setChannel(channelId));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "secretsecret", "Bot " + TOKEN, "\"" + TOKEN + "\"", TOKEN + "\n" + TOKEN})
    void rejectsInvalidTokenWithoutShowingIt(String token) {
        CommandResult result = commands.setBotToken(token);
        assertRejected(result);
        assertHidesToken(result, false);
    }

    @Test
    void unexpectedExceptionHidesToken() {
        control.unexpected = new IllegalArgumentException("bad value: " + TOKEN, new RuntimeException(TOKEN));
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> commands.setBotToken(TOKEN));
        assertFalse(thrown.toString().contains("secret"));
        assertNull(thrown.getCause());
    }

    @Test
    void playersCanUseBotTokenOnlyWhenTheFileAllowsIt() {
        String refusal = String.join(
                "\n", commands.botTokenRefusalForPlayers().orElseThrow().lines());
        assertTrue(refusal.contains("config/discordbridge-server.toml"));
        assertTrue(refusal.contains("allow_player_setup_bot_token = true under [minecraft]"));
        assertTrue(refusal.contains("discordbridge reload"));
        control.file.put(ConfigItems.ALLOW_PLAYER_SETUP_BOT_TOKEN.path(), true);
        assertTrue(commands.botTokenRefusalForPlayers().isEmpty());
        control.loaded = false;
        assertTrue(commands.botTokenRefusalForPlayers().isPresent());
    }

    @Test
    void brokenFileKeepsPreviousSettings() {
        control.broken = true;
        for (CommandResult result : changeEverything()) {
            String text = String.join("\n", result.lines());
            assertHidesToken(result, false);
            assertTrue(text.contains("near line 130"));
            assertTrue(text.contains("keeps using the previous settings"));
            assertFalse(text.contains("Nothing was changed"));
            assertTrue(text.contains("discordbridge reload"));
        }
        assertEquals(Map.of(), control.file);
    }

    @Test
    void worksBeforeConfigIsLoaded() {
        control.loaded = false;
        control.broken = true;
        assertEquals(3, commands.requiredLevel());
        assertTrue(commands.help().success());
        for (CommandResult result : changeEverything()) {
            assertNotRunning(result);
        }
        assertNotRunning(commands.getChannel());
        assertNotRunning(commands.getMessage("chat"));
    }

    @Test
    void showsChannel() {
        assertTrue(commands.getChannel().lines().get(0).contains("discordbridge channel set"));
        commands.setChannel(CHANNEL);
        assertEquals(
                List.of("Discord channel: " + CHANNEL), commands.getChannel().lines());
        control.channelNames.put(CHANNEL, "general");
        assertEquals(
                List.of("Discord channel: #general (" + CHANNEL + ")"),
                commands.getChannel().lines());
        commands.removeChannel();
        assertEquals("", saved(ConfigItems.CHANNEL_ID));
    }

    @Test
    void togglesEveryMessageType() {
        for (String type : commands.messageTypes()) {
            assertEquals(
                    List.of(type + " is enabled."), commands.getMessage(type).lines());
            assertTrue(commands.setMessage(type, false).success());
            assertEquals(
                    List.of(type + " is disabled."), commands.getMessage(type).lines());
        }
        assertFalse(commands.getMessage("unknown").success());
        assertFalse(commands.setMessage("unknown", true).success());
    }

    private List<CommandResult> changeEverything() {
        List<Function<CommandService, CommandResult>> changes = List.of(
                service -> service.setLanguage("ja-JP"),
                service -> service.setBotToken(TOKEN),
                CommandService::removeBotToken,
                service -> service.setChannel(CHANNEL),
                CommandService::removeChannel,
                CommandService::reload,
                service -> service.setMessage("chat", false));
        return changes.stream().map(change -> change.apply(commands)).toList();
    }

    private Object saved(ConfigItem<?> item) {
        return control.file.get(item.path());
    }

    private void assertRejected(CommandResult result) {
        assertFalse(result.success());
        assertEquals(Map.of(), control.file);
    }

    private static void assertHidesToken(CommandResult result, boolean success) {
        assertEquals(success, result.success());
        assertFalse(result.toString().contains("secret"));
    }

    private static void assertNotRunning(CommandResult result) {
        String text = String.join("\n", result.lines());
        assertFalse(result.success());
        assertTrue(text.contains("not running"));
        assertTrue(text.contains("discordbridge reload"));
    }
}
