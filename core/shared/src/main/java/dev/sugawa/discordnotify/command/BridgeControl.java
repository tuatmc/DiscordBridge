package dev.sugawa.discordnotify.command;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigValues;
import java.util.List;
import java.util.Optional;

/** What commands can do with DiscordNotify. */
public interface BridgeControl {
    /** The current config. Empty before it is loaded. */
    Optional<ConfigValues> config();

    /** Reads the config again and applies it. */
    void reload() throws ConfigException;

    /** Changes, saves and applies values. */
    void update(List<ConfigChange<?>> changes) throws ConfigException;

    /** Empties a value. The notification goes to the destination from before. */
    void remove(ConfigItem<String> item) throws ConfigException;

    /** The name of a channel. Empty if unknown. */
    Optional<String> channelName(String channelId);
}
