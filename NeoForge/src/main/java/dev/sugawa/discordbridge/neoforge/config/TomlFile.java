package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordbridge.config.ConfigException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** tomlのファイルの読み書き. */
final class TomlFile {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    /** Night Configは最後の項目より後のコメントを捨てるので, 読む間だけ末尾に足して受け取るテーブル. */
    private static final String END_TABLE = "discordbridge-end-of-file";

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
        CommentedConfig config = parse(readText().replace("\r\n", "\n") + "\n[" + END_TABLE + "]\n");
        boolean endsWithComment = config.removeComment(END_TABLE) != null;
        config.remove(END_TABLE);
        return new TomlDocument(config, endsWithComment);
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
            InPlaceWriter.write(path, toml);
        } catch (ContentLostException e) {
            String message = "Cannot write " + path + ": " + e.getMessage() + NumberedBackup.describeNewest(path);
            LOGGER.error(message);
            throw new ConfigException(message, e);
        } catch (IOException e) {
            throw new ConfigException("Cannot write " + path + ": " + e, e);
        }
    }

    /** 今のファイルを.bakに残す. */
    void backUp() throws ConfigException {
        try {
            Path backup = NumberedBackup.create(path);
            LOGGER.warn("Correcting {}. Its previous content is in {}", path, backup);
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
                    "Cannot read " + path + ": invalid TOML near line " + stoppedLine(toml, reader)
                            + newlineAdvice(toml),
                    null);
        }
    }

    /** 標準は単独のCRを改行と認めない. */
    private static String newlineAdvice(String toml) {
        boolean hasLoneCarriageReturn = toml.replace("\r\n", "\n").contains("\r");
        return hasLoneCarriageReturn ? ", it has CR line breaks, save it with LF or CRLF line breaks" : "";
    }

    private static long stoppedLine(String toml, StringReader rest) {
        long allLines = toml.lines().count();
        long restLines = new BufferedReader(rest).lines().count();
        return Math.min(allLines, allLines - restLines + 1);
    }
}
