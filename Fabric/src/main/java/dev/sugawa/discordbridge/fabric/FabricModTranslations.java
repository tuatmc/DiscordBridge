package dev.sugawa.discordbridge.fabric;

import dev.sugawa.discordbridge.language.LanguageFiles;
import dev.sugawa.discordbridge.platform.ModTranslations;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.ModContainer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** FabricのModが持つ翻訳. */
final class FabricModTranslations implements ModTranslations {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final String BUILTIN = "builtin";

    private final List<ModContainer> mods;

    /** Minecraft本体とJavaを除いたModから読む. */
    FabricModTranslations(Collection<ModContainer> allMods) {
        mods = allMods.stream()
                .filter(mod -> !BUILTIN.equals(mod.getMetadata().getType()))
                .toList();
    }

    @Override
    public Map<String, String> load(String languageCode) {
        Map<String, String> translations = new HashMap<>();
        for (ModContainer mod : mods) {
            translations.putAll(loadMod(mod, languageCode));
        }
        return translations;
    }

    private static Map<String, String> loadMod(ModContainer mod, String languageCode) {
        Map<String, String> translations = new HashMap<>();
        try {
            for (Path root : mod.getRootPaths()) {
                translations.putAll(LanguageFiles.readAssets(root, languageCode));
            }
        } catch (IOException | RuntimeException e) {
            LOGGER.warn(
                    "Could not read the {} translations of the mod {}",
                    languageCode,
                    mod.getMetadata().getId(),
                    e);
        }
        return translations;
    }
}
