package dev.sugawa.discordbridge.neoforge;

import dev.sugawa.discordbridge.neoforge.version.ModLanguageFiles;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.util.HashMap;
import java.util.Map;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.locating.IModFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForgeが読み込んだModの翻訳. */
final class NeoForgeModTranslations implements ModTranslations {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    @Override
    public Map<String, String> load(String languageCode) {
        Map<String, String> translations = new HashMap<>();
        for (IModFileInfo info : ModList.get().getModFiles()) {
            translations.putAll(read(info.getFile(), languageCode));
        }
        return translations;
    }

    private static Map<String, String> read(IModFile file, String languageCode) {
        try {
            return ModLanguageFiles.read(file, languageCode);
        } catch (RuntimeException e) {
            LOGGER.warn("Could not read the {} translations of {}", languageCode, file.getFileName(), e);
            return Map.of();
        }
    }
}
