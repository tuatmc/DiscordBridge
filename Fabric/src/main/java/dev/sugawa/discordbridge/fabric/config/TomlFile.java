package dev.sugawa.discordbridge.fabric.config;

import dev.sugawa.discordbridge.config.ConfigException;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** tomlのファイル. 権限を変えないよう, 置き換えずに上書きする. */
final class TomlFile {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final Path path;

    /** ファイルの場所を渡す. まだ読まない. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** 読む. 無ければ空の内容を返す. */
    TomlDocument read() throws ConfigException {
        try {
            return TomlDocument.parse(readText());
        } catch (CharacterCodingException e) {
            throw new ConfigException("Cannot read " + path + ": it is not saved as UTF-8", e);
        } catch (IOException e) {
            throw new ConfigException("Cannot read " + path + ": " + e, e);
        } catch (InvalidTomlException e) {
            throw new ConfigException("Cannot read " + path + ": " + e.getMessage(), e);
        }
    }

    private String readText() throws IOException {
        try {
            return Files.readString(path);
        } catch (NoSuchFileException e) {
            return "";
        }
    }

    /** 書く. */
    void write(TomlDocument document) throws ConfigException {
        String text = document.render();
        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            InPlaceWriter.write(path, text);
        } catch (ContentLostException e) {
            String message = "Cannot write " + path + ": " + e.getMessage();
            LOGGER.error(message);
            throw new ConfigException(message, e);
        } catch (IOException e) {
            throw new ConfigException("Cannot write " + path + ": " + e, e);
        }
    }
}
