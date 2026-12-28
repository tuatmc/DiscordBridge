package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.language.LangFormat;
import dev.sugawa.discordnotify.language.LanguageFiles;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Translations in the mods that Forge loaded. */
final class ForgeModTranslations implements ModTranslations {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    @Override
    public Map<String, String> load(String languageCode) {
        Map<String, String> translations = new HashMap<>();
        modFiles().forEach(file -> translations.putAll(read(file, languageCode)));
        return translations;
    }

    /** Mods can share a file, and the containers of Minecraft and of coremods have none that exists. */
    private static Set<File> modFiles() {
        return Loader.instance().getActiveModList().stream()
                .map(ModContainer::getSource)
                .filter(file -> file != null && file.exists())
                .collect(Collectors.toSet());
    }

    private static Map<String, String> read(File file, String languageCode) {
        try {
            return file.isDirectory() ? readAssets(file.toPath(), languageCode) : readJar(file.toPath(), languageCode);
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Could not read the {} translations of {}", languageCode, file.getName(), e);
            return Collections.emptyMap();
        }
    }

    private static Map<String, String> readJar(Path file, String languageCode) throws IOException {
        try (FileSystem jar = FileSystems.newFileSystem(file, (ClassLoader) null)) {
            return readAssets(jar.getPath("/"), languageCode);
        }
    }

    private static Map<String, String> readAssets(Path root, String languageCode) throws IOException {
        return LanguageFiles.readAssets(root, new LangFormat(), languageCode);
    }
}
