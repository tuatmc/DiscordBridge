package dev.sugawa.discordnotify.config.toml;

import static dev.sugawa.discordnotify.testing.TestValues.read;
import static dev.sugawa.discordnotify.testing.TestValues.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TomlConfigProviderTest {
    private static final String EDITED = "# top\n"
            + "[discord]\n"
            + "channel_id = \"1\" # mine\n"
            + "unknown = [1, 2]\n"
            + "\n"
            + "# chat section\n"
            + "[minecraft.chat]\n"
            + "json = '{\"content\": \"${message}\"}'\n"
            + "enabled = false\n"
            + "\n"
            + "[other]\n"
            + "key = \"kept\"\n"
            + "# end 1\n"
            + "# end 2";

    @TempDir
    private Path directory;

    private Path file;
    private TomlConfigProvider provider;

    @BeforeEach
    void createProvider() {
        file = directory.resolve("discordnotify-server.toml");
        provider = new TomlConfigProvider(directory);
    }

    @Test
    void createsReadableDefaults() throws Exception {
        assertDefaults(provider.load());
        String text = read(file);
        assertTrue(
                text.contains("\n"
                        + "  # Notification of chat messages\n"
                        + "  [minecraft.chat]\n"
                        + "    # Whether to send this notification\n"
                        + "    enabled = true\n"
                        + "    json = '''\n"
                        + "{\n"
                        + "  \"embeds\": [{\n"),
                text);
        assertFalse(Arrays.stream(text.split("\n")).anyMatch(line -> line.trim().equals("#")), text);
        assertDefaults(provider.load());
        assertEquals(text, read(file));
    }

    @Test
    void addsOnlyMissingItems() throws Exception {
        write(file, EDITED);
        ConfigValues values = provider.load();
        assertEquals("1", values.get(ConfigItems.CHANNEL_ID));
        assertEquals("{\"content\": \"${message}\"}", values.get(ConfigItems.json(NotificationType.CHAT)));
        assertFalse(values.get(ConfigItems.enabled(NotificationType.CHAT)));
        String text = read(file);
        assertInOrder(
                text,
                "# top\n[discord]\n",
                "# mine\n  channel_id = \"1\"\n  unknown = [1, 2]\n",
                "  # chat section\n  [minecraft.chat]\n",
                "    json = '{\"content\": \"${message}\"}'\n    enabled = false\n",
                "[other]\n  key = \"kept\"\n\n# end 1\n# end 2\n");
        provider.load();
        assertEquals(text, read(file));
    }

    @Test
    void completeFileIsNotWritten() throws Exception {
        provider.load();
        String text = read(file).replace("    enabled", "enabled") + "\n\n";
        write(file, text);
        provider.load();
        assertEquals(text, read(file));
    }

    @Test
    void overwritesInPlaceWithoutBackup() throws Exception {
        write(file, EDITED);
        Path link = Files.createLink(directory.resolve("link"), file);
        provider.load();
        provider.update(Collections.singletonList(new ConfigChange<>(ConfigItems.LANGUAGE, "ja-JP")));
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
        write(file, text);
        assertFalse(
                stackTrace(assertThrows(ConfigException.class, provider::load)).contains("SECRET"));
        ConfigChange<String> change = new ConfigChange<>(ConfigItems.CHANNEL_ID, "2");
        assertThrows(ConfigException.class, () -> provider.update(Collections.singletonList(change)));
        assertEquals(text, read(file));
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
        write(file, read(file).replace("\"en-US\"", "\"ja-JP\" # edited"));
        ConfigValues values =
                provider.update(Collections.singletonList(new ConfigChange<>(ConfigItems.BOT_TOKEN, "token")));
        assertEquals("token", values.get(ConfigItems.BOT_TOKEN));
        assertEquals("ja-JP", values.get(ConfigItems.LANGUAGE));
        assertTrue(read(file).contains("# edited\n  language = \"ja-JP\"\n"));
        assertEquals("token", provider.load().get(ConfigItems.BOT_TOKEN));
    }

    @Test
    void invalidValueStaysInFile() throws Exception {
        write(file, "[minecraft]\nop_permission = 9\n[discord]\nchannel_id = 123\n");
        ConfigValues values = provider.load();
        assertEquals(3, values.get(ConfigItems.OP_PERMISSION));
        assertEquals("", values.get(ConfigItems.CHANNEL_ID));
        assertInOrder(read(file), "op_permission = 9\n", "channel_id = 123\n");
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
        provider.update(Collections.singletonList(new ConfigChange<>(item, text)));
        assertEquals(text, provider.load().get(item));
    }

    @Test
    void windowsFileKeepsMultilineJson() throws Exception {
        provider.load();
        String text = read(file);
        write(file, "﻿" + text.replace("\n", "\r\n"));
        assertDefaults(provider.update(Collections.emptyList()));
        assertEquals(text, read(file));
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
