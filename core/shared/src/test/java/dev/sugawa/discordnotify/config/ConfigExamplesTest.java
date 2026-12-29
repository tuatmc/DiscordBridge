package dev.sugawa.discordnotify.config;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.discord.rest.DiscordTarget;
import dev.sugawa.discordnotify.notification.NotificationRenderer;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ConfigExamplesTest {
    private static final Path EXAMPLES = Paths.get("../../docs/config");
    private static final Map<String, String> VARIABLES = map(
            "displayName", "Steve",
            "avatarUrl", "https://example.com/a.png",
            "message", "hi",
            "advancementTitle", "t",
            "deathMessage", "d");

    static Stream<Path> languages() throws IOException {
        return Files.list(EXAMPLES);
    }

    @ParameterizedTest
    @MethodSource("languages")
    void exampleHasEveryItemInOrderWithValidValues(Path language) throws Exception {
        Config toml = parse(language.resolve("discordnotify-server.toml"));
        assertEquals(paths(ConfigItems.all()), flatten(toml, new ArrayList<>(), new ArrayList<>()));
        for (ConfigItem<?> item : ConfigItems.all()) {
            assertTrue(item.accepts(toml.get(item.path())), () -> String.join(".", item.path()));
        }
        ConfigValues config = new TomlConfigProvider(language).load();
        assertEquals(language.getFileName().toString(), fileName(config.get(ConfigItems.LANGUAGE)));
        for (NotificationType type : NotificationType.values()) {
            assertRenders(config, type);
        }
    }

    private static Config parse(Path file) throws IOException {
        Config toml = TomlFormat.newConfig(LinkedHashMap::new);
        try (Reader reader = Files.newBufferedReader(file)) {
            TomlFormat.instance().createParser().parse(reader, toml, ParsingMode.REPLACE);
        }
        return toml;
    }

    private static List<List<String>> paths(List<ConfigItem<?>> items) {
        return items.stream().map(ConfigItem::path).collect(Collectors.toList());
    }

    private static List<List<String>> flatten(Config table, List<String> prefix, List<List<String>> out) {
        for (Config.Entry entry : table.entrySet()) {
            List<String> path = new ArrayList<>(prefix);
            path.add(entry.getKey());
            if (entry.getValue() instanceof Config) {
                flatten((Config) entry.getValue(), path, out);
            } else {
                out.add(path);
            }
        }
        return out;
    }

    private static String fileName(String language) {
        return language.toLowerCase(Locale.ROOT).replace('-', '_');
    }

    private static void assertRenders(ConfigValues config, NotificationType type) {
        Map<String, String> variables = new HashMap<>(VARIABLES);
        variables
                .keySet()
                .removeIf(name -> !ConfigItems.json(type).defaultValue().contains("${" + name + "}"));
        String json = NotificationRenderer.render(config, type, new DiscordTarget("t", "1"), variables)
                .orElseThrow(() -> new AssertionError(type.key()))
                .json();
        assertFalse(json.contains("${"), json);
    }
}
