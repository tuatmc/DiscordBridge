package dev.sugawa.discordbridge;

import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.config.NotificationType;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** メモリ上のConfig. 通知の本文は種類の名前にする. */
final class FakeConfig implements ConfigProvider {
    private final Map<List<String>, Object> file = new HashMap<>();
    boolean broken;

    FakeConfig() {
        for (NotificationType type : NotificationType.values()) {
            edit(ConfigItems.json(type), "{\"content\":\"" + type.key() + "\"}");
        }
        edit(ConfigItems.BOT_TOKEN, "token");
        edit(ConfigItems.CHANNEL_ID, "123");
    }

    <T> void edit(ConfigItem<T> item, T value) {
        file.put(item.path(), value);
    }

    @Override
    public ConfigValues load() throws ConfigException {
        if (broken) {
            throw new ConfigException("broken", null);
        }
        return ConfigValues.read(Map.copyOf(file)::get);
    }

    @Override
    public ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException {
        load();
        changes.forEach(change -> file.put(change.item().path(), change.value()));
        return load();
    }
}
