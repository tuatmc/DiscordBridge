package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.concurrent.SynchronizedConfig;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.Reader;
import java.util.LinkedHashMap;

/** Parses TOML and keeps the order of the items. */
final class TomlText {
    private TomlText() {}

    /** A config without items. */
    static SynchronizedConfig emptyConfig() {
        return new SynchronizedConfig(TomlFormat.instance(), LinkedHashMap::new);
    }

    /**
     * Reads like NeoForge does. Throws the exception of Night Config if it cannot be read. Its text can contain parts
     * of the file.
     */
    static CommentedConfig parse(Reader reader) {
        SynchronizedConfig config = emptyConfig();
        config.bulkCommentedUpdate(view -> {
            new TomlParser().parse(reader, view, ParsingMode.REPLACE);
        });
        return config;
    }
}
