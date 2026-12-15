package dev.sugawa.discordbridge.command;

import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigValues;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class FakeBridgeControl implements BridgeControl {
    final Map<List<String>, Object> file = new HashMap<>();
    final Map<String, String> channelNames = new HashMap<>();
    boolean loaded = true;
    boolean broken;
    RuntimeException unexpected;

    @Override
    public Optional<ConfigValues> config() {
        return loaded ? Optional.of(ConfigValues.read(file::get)) : Optional.empty();
    }

    @Override
    public void reload() throws ConfigException {
        if (unexpected != null) {
            throw unexpected;
        }
        if (broken) {
            throw new ConfigException("Cannot read config.toml: invalid TOML near line 130", null);
        }
        loaded = true;
    }

    @Override
    public void update(List<ConfigChange<?>> changes) throws ConfigException {
        reload();
        changes.forEach(change -> file.put(change.item().path(), change.value()));
    }

    @Override
    public void remove(ConfigItem<String> item) throws ConfigException {
        reload();
        file.put(item.path(), "");
    }

    @Override
    public Optional<String> channelName(String channelId) {
        return Optional.ofNullable(channelNames.get(channelId));
    }
}
