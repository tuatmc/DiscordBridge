package dev.sugawa.discordbridge.fabric.config;

import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Night Configでtomlを読み書きするConfigProvider. */
public final class FabricConfigProvider implements ConfigProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final String FILE_NAME = "discordbridge-server.toml";

    private final TomlFile file;

    /** Configを置くディレクトリを渡す. */
    public FabricConfigProvider(Path configDirectory) {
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
