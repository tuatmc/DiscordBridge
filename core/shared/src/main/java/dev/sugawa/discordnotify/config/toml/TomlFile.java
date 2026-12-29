package dev.sugawa.discordnotify.config.toml;

import dev.sugawa.discordnotify.config.ConfigException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** A TOML file. Written in place to keep its permissions. */
final class TomlFile {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private final Path path;

    /** Takes the path. Does not read yet. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** Reads the file. Empty content if it is missing. */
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

    /** Decodes strictly, so that a file in another encoding is not overwritten. */
    private String readText() throws IOException {
        try {
            ByteBuffer content = ByteBuffer.wrap(Files.readAllBytes(path));
            return StandardCharsets.UTF_8.newDecoder().decode(content).toString();
        } catch (NoSuchFileException e) {
            return "";
        }
    }

    /** Writes the file. */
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
