package dev.sugawa.discordnotify.notification;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import dev.sugawa.discordnotify.discord.rest.DiscordTarget;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class JaConfigExampleTest {
    private static final Path EXAMPLE = Paths.get("../../docs/config/ja_jp.toml");

    @Test
    void exampleHasEveryItemInOrderAndValidJson() throws IOException {
        Config toml = TomlFormat.newConfig(LinkedHashMap::new);
        try (Reader reader = Files.newBufferedReader(EXAMPLE, StandardCharsets.UTF_8)) {
            TomlFormat.instance().createParser().parse(reader, toml, ParsingMode.REPLACE);
        }
        assertEquals(paths(ConfigItems.all()), flatten(toml, new ArrayList<>(), new ArrayList<>()));
        ConfigValues config = ConfigValues.read(path -> toml.get(path));
        Map<String, String> variables = map(
                "displayName", "Steve",
                "avatarUrl", "https://example.com/a.png",
                "message", "hi",
                "advancementTitle", "t",
                "deathMessage", "d");
        for (NotificationType type : NotificationType.values()) {
            assertTrue(
                    NotificationRenderer.render(config, type, new DiscordTarget("t", "1"), variables)
                            .isPresent(),
                    type.key());
        }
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
}
