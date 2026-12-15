package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordbridge.config.ConfigException;
import java.io.IOException;
import java.io.LineNumberReader;
import java.io.StringReader;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;

/** tomlのファイルの読み書き. */
final class TomlFile {
    private final Path path;

    /** ファイルはまだ無くてもよい. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** ファイルがあるか. */
    boolean exists() {
        return Files.exists(path);
    }

    /** ファイルを読む. */
    TomlDocument read() throws ConfigException {
        String toml = readText();
        return new TomlDocument(parse(toml), endsWithComment(toml));
    }

    /** 権限とinodeを変えないよう, 置き換えずに上書きする. */
    void write(CommentedConfig config) throws ConfigException {
        String toml = TomlText.format(config);
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, toml);
        } catch (IOException e) {
            throw new ConfigException("Cannot write " + path + ": " + e, e);
        }
    }

    /** 今のファイルを.bakに残す. */
    void backUp() throws ConfigException {
        try {
            NumberedBackup.create(path);
        } catch (IOException e) {
            throw new ConfigException("Cannot back up " + path + " before correcting it: " + e, e);
        }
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

    /** Night Configの例外はトークンを含みうるので, 原因にも入れず行番号だけを伝える. */
    private CommentedConfig parse(String toml) throws ConfigException {
        LineNumberReader reader = new LineNumberReader(new StringReader(toml));
        try {
            return TomlText.parse(reader);
        } catch (RuntimeException e) {
            long line = Math.min(reader.getLineNumber() + 1, toml.lines().count());
            throw new ConfigException("Cannot read " + path + ": invalid TOML near line " + line, null);
        }
    }

    private static boolean endsWithComment(String toml) {
        String content = toml.stripTrailing();
        return content.substring(content.lastIndexOf('\n') + 1).stripLeading().startsWith("#");
    }
}
