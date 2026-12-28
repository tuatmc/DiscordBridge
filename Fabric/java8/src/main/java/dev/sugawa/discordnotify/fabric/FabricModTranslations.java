package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFiles;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.loader.api.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Translations in the mods of Fabric. */
final class FabricModTranslations implements ModTranslations {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final String BUILTIN = "builtin";

    private final List<ModContainer> mods;

    /** Reads all mods but Minecraft itself and Java. */
    FabricModTranslations(Collection<ModContainer> allMods) {
        mods = allMods.stream()
                .filter(mod -> !BUILTIN.equals(mod.getMetadata().getType()))
                .collect(Collectors.toList());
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
                translations.putAll(LanguageFiles.readAssets(root, new JsonFormat(), languageCode));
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
