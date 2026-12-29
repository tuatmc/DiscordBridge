package dev.sugawa.discordnotify.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordnotify.config.ConfigException;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Reads and writes a TOML file. */
final class TomlFile {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private final Path path;

    /** Takes the path. The file may be missing. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** Reads the file. Empty if it is missing. */
    TomlDocument read() throws ConfigException {
        if (Files.notExists(path)) {
            return TomlText.parse("", path);
        }
        return TomlText.parse(readText(), path);
    }

    private String readText() throws ConfigException {
        try {
            return Files.readString(path);
        } catch (CharacterCodingException e) {
            throw new ConfigException("Cannot read " + path + ": it is not saved as UTF-8", e);
        } catch (IOException e) {
            throw new ConfigException("Cannot read " + path + ": " + e, e);
        }
    }

    /** Writes in place, which keeps permissions and the inode. */
    void write(CommentedConfig config) throws ConfigException {
        String text = TomlRenderer.render(config);
        try {
            Files.createDirectories(path.getParent());
            InPlaceWriter.write(path, text);
        } catch (ContentLostException e) {
            String message = "Cannot write " + path + ": " + e.getMessage() + NumberedBackup.describeNewest(path);
            LOGGER.error(message);
            throw new ConfigException(message, e);
        } catch (IOException e) {
            throw new ConfigException("Cannot write " + path + ": " + e, e);
        }
    }

    /** Keeps a copy as .bak, if the file exists. */
    void backUp() throws ConfigException {
        if (Files.notExists(path)) {
            return;
        }
        try {
            Path backup = NumberedBackup.create(path);
            LOGGER.warn("Correcting {}. Its previous content is in {}", path, backup);
        } catch (IOException e) {
            throw new ConfigException("Cannot back up " + path + ": " + e, e);
        }
    }
}
