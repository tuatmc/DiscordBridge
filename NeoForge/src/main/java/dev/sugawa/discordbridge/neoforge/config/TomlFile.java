package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordbridge.config.ConfigException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;

/** tomlのファイルの読み書き. */
final class TomlFile {
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final Path path;

    /** ファイルはまだ無くてもよい. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** ファイルがあるか. */
    boolean exists() {
        return Files.exists(path);
    }

    /** 改行をLFに揃えて読む. 揃えなければ読めない内容は, 標準が消すので読めないものとする. */
    TomlDocument read() throws ConfigException {
        readUnchanged();
        String content = readText().replace("\r\n", "\n");
        return new TomlDocument(parse(content), endsWithComment(content));
    }

    /** NeoForgeの標準と同じように, 文字を何も変えずに読む. */
    CommentedConfig readUnchanged() throws ConfigException {
        return parse(readText());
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
            return requireNoByteOrderMark(Files.readString(path));
        } catch (CharacterCodingException e) {
            throw new ConfigException("Cannot read " + path + ": it is not saved as UTF-8", e);
        } catch (IOException e) {
            throw new ConfigException("Cannot read " + path + ": " + e, e);
        }
    }

    private String requireNoByteOrderMark(String toml) throws ConfigException {
        if (toml.startsWith(BYTE_ORDER_MARK)) {
            throw new ConfigException(
                    "Cannot read " + path + ": it starts with a byte order mark (BOM), save it as UTF-8 without BOM",
                    null);
        }
        return toml;
    }

    /** Night Configの例外はトークンを含みうるので, 原因にも入れず行番号だけを伝える. */
    private CommentedConfig parse(String toml) throws ConfigException {
        StringReader reader = new StringReader(toml);
        try {
            return TomlText.parse(reader);
        } catch (RuntimeException e) {
            throw new ConfigException(
                    "Cannot read " + path + ": invalid TOML near line " + stoppedLine(toml, reader), null);
        }
    }

    private static long stoppedLine(String toml, StringReader rest) {
        long allLines = toml.lines().count();
        long restLines = new BufferedReader(rest).lines().count();
        return Math.min(allLines, allLines - restLines + 1);
    }

    private static boolean endsWithComment(String toml) {
        String content = toml.stripTrailing();
        return content.substring(content.lastIndexOf('\n') + 1).stripLeading().startsWith("#");
    }
}
