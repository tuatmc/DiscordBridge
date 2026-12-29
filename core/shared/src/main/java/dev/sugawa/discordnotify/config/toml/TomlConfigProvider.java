package dev.sugawa.discordnotify.config.toml;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Reads and writes the TOML config with Night Config. Only completes the file, never corrects it. */
public final class TomlConfigProvider implements ConfigProvider {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final String FILE_NAME = "discordnotify-server.toml";

    private final TomlFile file;

    /** Takes the directory of the config. */
    public TomlConfigProvider(Path configDirectory) {
        file = new TomlFile(configDirectory.resolve(FILE_NAME));
    }

    @Override
    public ConfigValues load() throws ConfigException {
        TomlDocument document = file.read();
        if (addMissingItems(document)) {
            file.write(document);
        }
        return valuesOf(document);
    }

    @Override
    public ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException {
        TomlDocument document = file.read();
        if (document.isEmpty()) {
            addMissingItems(document);
        }
        for (ConfigChange<?> change : changes) {
            document.put(change.item(), change.value());
        }
        file.write(document);
        return valuesOf(document);
    }

    private static boolean addMissingItems(TomlDocument document) {
        boolean added = false;
        for (ConfigItem<?> item : ConfigItems.all()) {
            if (document.get(item.path()) == null) {
                document.put(item, item.defaultValue());
                added = true;
            }
        }
        return added;
    }

    private static ConfigValues valuesOf(TomlDocument document) {
        for (ConfigItem<?> item : ConfigItems.all()) {
            Object value = document.get(item.path());
            if (value != null && !item.accepts(value)) {
                LOGGER.warn(
                        "{} in {} has an invalid value, using the default", String.join(".", item.path()), FILE_NAME);
            }
        }
        return ConfigValues.read(document::get);
    }
}
