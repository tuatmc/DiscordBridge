package dev.sugawa.discordbridge.forge1710;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;
import dev.sugawa.discordbridge.language.LanguageFiles;
import dev.sugawa.discordbridge.language.LanguageFormat;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Forge 1.7.10で読み込まれたModの旧形式の翻訳. */
public final class LegacyModTranslations implements ModTranslations {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private final Path overrides;

    /** Modのリソースはローダーが持つ実体から読む. */
    public LegacyModTranslations(Path serverDirectory) {
        overrides = serverDirectory.resolve("config/discordbridge/lang");
    }

    @Override
    public Map<String, String> load(String languageCode) {
        Set<Path> sources = new LinkedHashSet<>();
        for (ModContainer mod : Loader.instance().getActiveModList()) {
            if (mod.getSource() != null) {
                sources.add(mod.getSource().toPath());
            }
        }
        return loadSources(sources, languageCode);
    }

    /** Modの読み込み順に結合し, 最後にサーバーの手動翻訳を優先する. */
    Map<String, String> loadSources(Iterable<Path> sources, String languageCode) {
        Map<String, String> translations = new HashMap<>();
        for (Path source : sources) {
            try {
                if (Files.isDirectory(source)) {
                    translations.putAll(LanguageFiles.readAssets(source, languageCode, LanguageFormat.LEGACY_LANG));
                } else if (Files.isRegularFile(source)) {
                    try (FileSystem jar = FileSystems.newFileSystem(source)) {
                        translations.putAll(
                                LanguageFiles.readAssets(jar.getPath("/"), languageCode, LanguageFormat.LEGACY_LANG));
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Could not read the {} translations from {}", languageCode, source, e);
            }
        }
        readOverrides(translations, languageCode);
        return translations;
    }

    private void readOverrides(Map<String, String> translations, String code) {
        if (!Files.isDirectory(overrides)) {
            return;
        }
        try (Stream<Path> entries = Files.list(overrides)) {
            for (Path file : entries.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equalsIgnoreCase(code + ".lang"))
                    .sorted()
                    .toList()) {
                try (InputStream input = Files.newInputStream(file)) {
                    translations.putAll(LanguageFiles.parse(input, LanguageFormat.LEGACY_LANG));
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Could not read the {} translation overrides from {}", code, overrides, e);
        }
    }
}
