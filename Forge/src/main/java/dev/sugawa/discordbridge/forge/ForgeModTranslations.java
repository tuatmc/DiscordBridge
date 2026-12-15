package dev.sugawa.discordbridge.forge;

import dev.sugawa.discordbridge.forge.version.LoadedModFiles;
import dev.sugawa.discordbridge.language.LanguageFiles;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraftforge.forgespi.locating.IModFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Forgeが読み込んだModの翻訳. */
public final class ForgeModTranslations implements ModTranslations {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    @Override
    public Map<String, String> load(String languageCode) {
        Map<String, String> translations = new HashMap<>();
        for (IModFile file : LoadedModFiles.list()) {
            translations.putAll(read(file, languageCode));
        }
        return translations;
    }

    private static Map<String, String> read(IModFile file, String languageCode) {
        try {
            return LanguageFiles.readAssets(file.getSecureJar().getRootPath(), languageCode);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read the {} translations of {}", languageCode, file.getFileName(), e);
            return Map.of();
        }
    }
}
