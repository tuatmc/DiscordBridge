package dev.sugawa.discordnotify.language;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipError;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Reads the .lang files in mods. */
public final class ModLangFiles {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private ModLangFiles() {}

    /** Merges the translations in all mods, which are jars or directories. Logs and skips what cannot be read. */
    public static Map<String, String> read(Collection<File> mods, String languageCode) {
        Map<String, String> translations = new HashMap<>();
        mods.forEach(mod -> translations.putAll(read(mod, languageCode)));
        return translations;
    }

    /** Java 8 throws a ZipError for a broken jar. */
    private static Map<String, String> read(File mod, String languageCode) {
        try {
            return mod.isDirectory() ? readAssets(mod.toPath(), languageCode) : readJar(mod.toPath(), languageCode);
        } catch (IOException | RuntimeException | ZipError e) {
            LOGGER.warn("Could not read the {} translations of {}", languageCode, mod.getName(), e);
            return Collections.emptyMap();
        }
    }

    private static Map<String, String> readJar(Path mod, String languageCode) throws IOException {
        try (FileSystem jar = FileSystems.newFileSystem(mod, (ClassLoader) null)) {
            return readAssets(jar.getPath("/"), languageCode);
        }
    }

    private static Map<String, String> readAssets(Path root, String languageCode) throws IOException {
        return LanguageFiles.readAssets(root, new LangFormat(), languageCode);
    }
}
