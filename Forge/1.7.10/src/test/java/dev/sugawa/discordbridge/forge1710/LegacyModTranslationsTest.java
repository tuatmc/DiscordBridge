package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyModTranslationsTest {
    @Test
    void mergesDirectoryJarAndManualOverrides(@TempDir Path directory) throws IOException {
        Path unpacked = directory.resolve("unpacked");
        writeAsset(unpacked, "shared=directory\nfirst=一\n");
        Path mod = directory.resolve("mod.jar");
        try (FileSystem jar = FileSystems.newFileSystem(URI.create("jar:" + mod.toUri()), Map.of("create", "true"))) {
            writeAsset(jar.getPath("/"), "shared=jar\nsecond=二\n");
        }
        Path overrides = Files.createDirectories(directory.resolve("config/discordbridge/lang"));
        Files.writeString(overrides.resolve("ja_JP.lang"), "shared=手動設定\nmanual=三\n");
        Files.writeString(overrides.resolve("en_US.lang"), "shared=English\n");
        Map<String, String> actual = new LegacyModTranslations(directory).loadSources(List.of(unpacked, mod), "ja_jp");
        assertEquals(Map.of("shared", "手動設定", "first", "一", "second", "二", "manual", "三"), actual);
    }

    @Test
    void usesOverridesWithoutAnyMod(@TempDir Path directory) throws IOException {
        Path overrides = Files.createDirectories(directory.resolve("config/discordbridge/lang"));
        Files.writeString(overrides.resolve("ja_jp.lang"), "achievement.test=ローカル実績\n");
        assertEquals(
                Map.of("achievement.test", "ローカル実績"),
                new LegacyModTranslations(directory).loadSources(List.of(), "ja_jp"));
    }

    private static void writeAsset(Path root, String content) throws IOException {
        Path lang = Files.createDirectories(root.resolve("assets/example/lang"));
        Files.writeString(lang.resolve("ja_JP.lang"), content);
    }
}
