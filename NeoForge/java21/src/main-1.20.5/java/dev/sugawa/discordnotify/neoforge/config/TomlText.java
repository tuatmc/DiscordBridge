package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.Reader;
import java.util.LinkedHashMap;

/** Parses TOML. */
final class TomlText {
    private TomlText() {}

    /** A config without items. */
    static CommentedConfig emptyConfig() {
        return TomlFormat.newConfig(LinkedHashMap::new);
    }

    /** Throws the exception of Night Config if it cannot be read. Its text can contain parts of the file. */
    static CommentedConfig parse(Reader reader) {
        CommentedConfig config = emptyConfig();
        new TomlParser().parse(reader, config, ParsingMode.REPLACE);
        return config;
    }
}
