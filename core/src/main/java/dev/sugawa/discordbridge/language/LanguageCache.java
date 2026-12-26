package dev.sugawa.discordbridge.language;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 取得した言語ファイルの置き場所. */
final class LanguageCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final Path directory;
    private final LanguageFormat format;

    /** 置くディレクトリを指定する. 無ければ書くときに作る. */
    LanguageCache(Path directory) {
        this(directory, LanguageFormat.JSON);
    }

    /** 保存する言語ファイルの形式も指定する. */
    LanguageCache(Path directory, LanguageFormat format) {
        this.directory = directory;
        this.format = format;
    }

    /** 無いか壊れていれば空. */
    Optional<Map<String, String>> read(String code) {
        Path file = file(code);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try (InputStream json = Files.newInputStream(file)) {
            return Optional.of(LanguageFiles.parse(json, format)).filter(translations -> !translations.isEmpty());
        } catch (IOException e) {
            LOGGER.warn("Ignored a broken language file: {}", file, e);
            return Optional.empty();
        }
    }

    /** 書き終えてから置き換える. 途中で止まっても元のファイルは変わらない. */
    synchronized void write(String code, byte[] json) throws IOException {
        Files.createDirectories(directory);
        Path temporary = directory.resolve(code + "." + format.extension() + ".tmp");
        try {
            Files.write(temporary, json);
            Files.move(temporary, file(code), StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Path file(String code) {
        return directory.resolve(code + "." + format.extension());
    }
}
