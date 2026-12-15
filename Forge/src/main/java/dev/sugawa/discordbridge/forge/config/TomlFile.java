package dev.sugawa.discordbridge.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordbridge.config.ConfigException;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** tomlファイルの読み書き. */
final class TomlFile {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final Path path;

    /** ファイルの場所を渡す. 無くてもよい. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** 順序を保って読む. ファイルが無ければ空. */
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

    /** 権限とinodeを変えないよう, 置き換えずに上書きする. */
    void write(CommentedConfig config) throws ConfigException {
        String text = TomlText.format(config);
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

    /** ファイルがあれば.bakに残す. */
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
