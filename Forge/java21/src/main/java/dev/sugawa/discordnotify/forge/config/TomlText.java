package dev.sugawa.discordnotify.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import dev.sugawa.discordnotify.config.ConfigException;
import java.io.LineNumberReader;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.LinkedHashMap;

/** Parses TOML. */
final class TomlText {
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    /** Added at the end while reading. It receives the comment there, which Night Config would drop. */
    private static final String END_TABLE = "discordnotify-end-of-file";

    private TomlText() {}

    /** Reports only the line if it cannot be read, because the exceptions of Night Config can contain the token. */
    static TomlDocument parse(String text, Path source) throws ConfigException {
        String content = normalize(text);
        CommentedConfig config = TomlFormat.newConfig(LinkedHashMap::new);
        LineNumberReader reader = new LineNumberReader(new StringReader(content + "[" + END_TABLE + "]\n"));
        try {
            TomlFormat.instance().createParser().parse(reader, config, ParsingMode.REPLACE);
            boolean endsWithComment = config.removeComment(END_TABLE) != null;
            config.remove(END_TABLE);
            return new TomlDocument(config, endsWithComment);
        } catch (RuntimeException e) {
            long line = Math.min(reader.getLineNumber() + 1, content.lines().count());
            throw new ConfigException("Cannot read " + source + ": invalid TOML near line " + line, null);
        }
    }

    private static String normalize(String text) {
        String content = text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text;
        return content.replace("\r\n", "\n") + "\n";
    }
}
