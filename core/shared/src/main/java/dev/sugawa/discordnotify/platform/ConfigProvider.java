package dev.sugawa.discordnotify.platform;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigValues;
import java.util.List;

/** Reads and writes the config file. Implemented for each loader. */
public interface ConfigProvider {
    /** Reads the file, adds missing items and returns the values. Creates a missing file. Throws and keeps the file if it is not TOML. */
    ConfigValues load() throws ConfigException;

    /** Reads the file again, writes only the changed items and returns all values. Throws and changes nothing if it is not readable. */
    ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException;
}
