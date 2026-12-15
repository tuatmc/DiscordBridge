package dev.sugawa.discordbridge.fabric.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.config.NotificationType;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FabricConfigProviderTest {
    private static final String EDITED = """
            # top
            [discord]
            channel_id = "1" # mine
            unknown = [1, 2]

            # chat section
            [minecraft.chat]
            json = '{"content": "${message}"}'
            enabled = false

            [other]
            key = "kept"
            # end 1
            # end 2""";

    @TempDir
    private Path directory;

    private Path file;
    private FabricConfigProvider provider;

    @BeforeEach
    void createProvider() {
        file = directory.resolve("discordbridge-server.toml");
        provider = new FabricConfigProvider(directory);
    }

    @Test
    void createsReadableDefaults() throws Exception {
        assertDefaults(provider.load());
        String text = Files.readString(file);
        assertTrue(text.contains("""

                  # Notification of chat messages
                  [minecraft.chat]
                    # Whether to send this notification
                    enabled = true
                    json = '''
                {
                  "embeds": [{
                """), text);
        assertFalse(text.lines().anyMatch(line -> line.strip().equals("#")), text);
        assertDefaults(provider.load());
        assertEquals(text, Files.readString(file));
    }

    @Test
    void addsOnlyMissingItems() throws Exception {
        Files.writeString(file, EDITED);
        ConfigValues values = provider.load();
        assertEquals("1", values.get(ConfigItems.CHANNEL_ID));
        assertEquals("{\"content\": \"${message}\"}", values.get(ConfigItems.json(NotificationType.CHAT)));
        assertFalse(values.get(ConfigItems.enabled(NotificationType.CHAT)));
        String text = Files.readString(file);
        assertInOrder(
                text,
                "# top\n[discord]\n",
                "# mine\n  channel_id = \"1\"\n  unknown = [1, 2]\n",
                "  # chat section\n  [minecraft.chat]\n",
                "    json = '{\"content\": \"${message}\"}'\n    enabled = false\n",
                "[other]\n  key = \"kept\"\n\n# end 1\n# end 2\n");
        provider.load();
        assertEquals(text, Files.readString(file));
    }

    @Test
    void completeFileIsNotWritten() throws Exception {
        provider.load();
        String text = Files.readString(file).replace("    enabled", "enabled") + "\n\n";
        Files.writeString(file, text);
        provider.load();
        assertEquals(text, Files.readString(file));
    }

    @Test
    void overwritesInPlaceWithoutBackup() throws Exception {
        Files.writeString(file, EDITED);
        Path link = Files.createLink(directory.resolve("link"), file);
        provider.load();
        provider.update(List.of(new ConfigChange<>(ConfigItems.LANGUAGE, "ja-JP")));
        assertTrue(Files.isSameFile(link, file));
        try (Stream<Path> files = Files.list(directory)) {
            assertEquals(2, files.count());
        }
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "[discord]\nbot_token = \"SECRET\nchannel_id = \"1\"\n",
                "[discord]\nbot_token = SECRET\n",
                "[discord]\nbot_token = \"SECRET\" x\n",
                "[discord]\nbot_token = \"SECRET\"\nbot_token = \"SECRET\"\n",
                "[discord]\nbot_token = '''SECRET",
                "discord = \"SECRET\"\n"
            })
    void unreadableFileStaysAndIsNotQuoted(String text) throws Exception {
        Files.writeString(file, text);
        assertFalse(
                stackTrace(assertThrows(ConfigException.class, provider::load)).contains("SECRET"));
        ConfigChange<String> change = new ConfigChange<>(ConfigItems.CHANNEL_ID, "2");
        assertThrows(ConfigException.class, () -> provider.update(List.of(change)));
        assertEquals(text, Files.readString(file));
    }

    @Test
    void otherEncodingIsNotOverwritten() throws IOException {
        byte[] bytes = "# é\n".getBytes(StandardCharsets.ISO_8859_1);
        Files.write(file, bytes);
        ConfigException e = assertThrows(ConfigException.class, provider::load);
        assertTrue(e.getMessage().contains("UTF-8"), e.getMessage());
        assertEquals(bytes.length, Files.size(file));
    }

    @Test
    void updateKeepsManualEdits() throws Exception {
        provider.load();
        Files.writeString(file, Files.readString(file).replace("\"en-US\"", "\"ja-JP\" # edited"));
        ConfigValues values = provider.update(List.of(new ConfigChange<>(ConfigItems.BOT_TOKEN, "token")));
        assertEquals("token", values.get(ConfigItems.BOT_TOKEN));
        assertEquals("ja-JP", values.get(ConfigItems.LANGUAGE));
        assertTrue(Files.readString(file).contains("# edited\n  language = \"ja-JP\"\n"));
        assertEquals("token", provider.load().get(ConfigItems.BOT_TOKEN));
    }

    @Test
    void invalidValueStaysInFile() throws Exception {
        Files.writeString(file, "[minecraft]\nop_permission = 9\n[discord]\nchannel_id = 123\n");
        ConfigValues values = provider.load();
        assertEquals(3, values.get(ConfigItems.OP_PERMISSION));
        assertEquals("", values.get(ConfigItems.CHANNEL_ID));
        assertInOrder(Files.readString(file), "op_permission = 9\n", "channel_id = 123\n");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "\n",
                "a\n",
                "\na",
                "a\nb",
                "it's \"a\" \\ b",
                "\"\\",
                "'''\n\"\"\"\\",
                "a\n'",
                "a\r\nb\r\n",
                "\t\u0000\u007f\u0085\n",
                " \n \n",
                "あ😀\n"
            })
    void writtenTextReadsBackTheSame(String text) throws Exception {
        ConfigItem<String> item = ConfigItems.json(NotificationType.CHAT);
        provider.update(List.of(new ConfigChange<>(item, text)));
        assertEquals(text, provider.load().get(item));
    }

    @Test
    void windowsFileKeepsMultilineJson() throws Exception {
        provider.load();
        String text = Files.readString(file);
        Files.writeString(file, "﻿" + text.replace("\n", "\r\n"));
        assertDefaults(provider.update(List.of()));
        assertEquals(text, Files.readString(file));
    }

    private static void assertDefaults(ConfigValues values) {
        for (ConfigItem<?> item : ConfigItems.all()) {
            assertEquals(item.defaultValue(), values.get(item));
        }
    }

    private static void assertInOrder(String text, String... parts) {
        int from = 0;
        for (String part : parts) {
            int index = text.indexOf(part, from);
            assertTrue(index >= 0, () -> part + "\nis not in order in\n" + text);
            from = index + part.length();
        }
    }

    private static String stackTrace(Throwable e) {
        StringWriter out = new StringWriter();
        e.printStackTrace(new PrintWriter(out));
        return out.toString();
    }
}
