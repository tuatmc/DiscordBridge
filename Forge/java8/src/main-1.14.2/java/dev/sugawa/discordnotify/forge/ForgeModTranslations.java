package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFiles;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.moddiscovery.ModFile;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Translations in the mods that Forge loaded. */
final class ForgeModTranslations implements ModTranslations {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    @Override
    public Map<String, String> load(String languageCode) {
        Map<String, String> translations = new HashMap<>();
        for (ModFileInfo info : ModList.get().getModFiles()) {
            translations.putAll(read(info.getFile(), languageCode));
        }
        return translations;
    }

    private static Map<String, String> read(ModFile file, String languageCode) {
        try {
            return LanguageFiles.readAssets(rootOf(file), new JsonFormat(), languageCode);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read the {} translations of {}", languageCode, file.getFileName(), e);
            return Collections.emptyMap();
        }
    }

    /** Forge gives only paths of files. */
    private static Path rootOf(ModFile file) {
        return file.findResource("assets").toAbsolutePath().getParent();
    }
}
