package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordnotify.config.ConfigException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Reads and writes a TOML file. */
final class TomlFile {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    /** Added at the end while reading. It receives the comment there, which Night Config would drop. */
    private static final String END_TABLE = "discordnotify-end-of-file";

    private final Path path;

    /** Takes the path. The file may be missing. */
    TomlFile(Path path) {
        this.path = path;
    }

    /** Does the file exist? */
    boolean exists() {
        return Files.exists(path);
    }

    /** Reads the file with LF line breaks. Refuses a file that only becomes readable by that. */
    TomlDocument read() throws ConfigException {
        readUnchanged();
        CommentedConfig config = parse(readText().replace("\r\n", "\n") + "\n[" + END_TABLE + "]\n");
        boolean endsWithComment = config.removeComment(END_TABLE) != null;
        config.remove(END_TABLE);
        return new TomlDocument(config, endsWithComment);
    }

    /** Reads the file as it is, like NeoForge does. */
    CommentedConfig readUnchanged() throws ConfigException {
        return parse(readText());
    }

    /** Writes in place, which keeps permissions and the inode. */
    void write(CommentedConfig config) throws ConfigException {
        String toml = TomlRenderer.render(config);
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

    /** Keeps a copy of the file as .bak. */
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

    /** Reports only the line, because the exceptions of Night Config can contain the token. */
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

    /** Night Config does not take a single CR as a line break. */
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
