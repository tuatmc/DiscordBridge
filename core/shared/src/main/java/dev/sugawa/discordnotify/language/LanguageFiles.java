package dev.sugawa.discordnotify.language;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Reads the language files of mods. */
public final class LanguageFiles {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private LanguageFiles() {}

    /** Merges the files of a language in assets/(any)/lang of modRoot. Empty if there is none. Logs and skips broken files. */
    public static Map<String, String> readAssets(Path modRoot, LanguageFormat format, String languageCode)
            throws IOException {
        Map<String, String> translations = new HashMap<>();
        for (Path file : findFiles(modRoot.resolve("assets"), format.fileNames(languageCode))) {
            try (InputStream content = Files.newInputStream(file)) {
                translations.putAll(format.parse(content));
            } catch (IOException e) {
                LOGGER.warn("Skipped a broken language file: {}", file.toUri(), e);
            }
        }
        return translations;
    }

    private static List<Path> findFiles(Path assets, List<String> fileNames) throws IOException {
        if (!Files.isDirectory(assets)) {
            return Collections.emptyList();
        }
        try (Stream<Path> namespaces = Files.list(assets)) {
            return namespaces
                    .sorted()
                    .map(namespace -> findFirst(namespace.resolve("lang"), fileNames))
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .collect(Collectors.toList());
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }

    private static Optional<Path> findFirst(Path directory, List<String> fileNames) {
        return fileNames.stream()
                .map(directory::resolve)
                .filter(Files::isRegularFile)
                .findFirst();
    }
}
