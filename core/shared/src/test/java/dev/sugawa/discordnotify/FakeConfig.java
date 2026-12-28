package dev.sugawa.discordnotify;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import dev.sugawa.discordnotify.util.Immutable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A config in memory. The text of each notification is the name of its type. */
final class FakeConfig implements ConfigProvider {
    private final Map<List<String>, Object> file = new HashMap<>();
    boolean broken;
    /** Runs once, after the next update has read its values and before it returns them. */
    Runnable duringUpdate = () -> {};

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
        return ConfigValues.read(Immutable.copy(file)::get);
    }

    @Override
    public ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException {
        load();
        changes.forEach(change -> file.put(change.item().path(), change.value()));
        ConfigValues values = load();
        Runnable task = duringUpdate;
        duringUpdate = () -> {};
        task.run();
        return values;
    }
}
