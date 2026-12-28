package dev.sugawa.discordnotify.language;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Where downloaded language files are kept. */
final class LanguageCache {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private final Path directory;
    private final LanguageFormat format;

    /** Takes the format and the directory, which is created when writing. */
    LanguageCache(Path directory, LanguageFormat format) {
        this.directory = directory;
        this.format = format;
    }

    /** Empty if missing or broken. */
    Optional<Map<String, String>> read(String code) {
        Path file = file(code);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try (InputStream content = Files.newInputStream(file)) {
            return Optional.of(format.parse(content)).filter(translations -> !translations.isEmpty());
        } catch (IOException e) {
            LOGGER.warn("Ignored a broken language file: {}", file, e);
            return Optional.empty();
        }
    }

    /** Replaces the file after writing everything, so that a crash does not break it. */
    synchronized void write(String code, byte[] content) throws IOException {
        Files.createDirectories(directory);
        Path file = file(code);
        Path temporary = directory.resolve(file.getFileName() + ".tmp");
        try {
            Files.write(temporary, content);
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path file(String code) {
        String fileName = format.fileNames(code).get(0);
        return directory.resolve(code + fileName.substring(fileName.lastIndexOf('.')));
    }
}
