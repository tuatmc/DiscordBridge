package dev.sugawa.discordnotify.config;

import dev.sugawa.discordnotify.util.Immutable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** The values of all items. Immutable. */
public final class ConfigValues {
    private final Map<List<String>, Object> values;

    private ConfigValues(Map<List<String>, Object> values) {
        this.values = Immutable.copy(values);
    }

    /** Reads every item by passing its path to lookup. Missing or unacceptable values become the default. */
    public static ConfigValues read(Function<List<String>, Object> lookup) {
        Map<List<String>, Object> values = new HashMap<>();
        for (ConfigItem<?> item : ConfigItems.all()) {
            values.put(item.path(), valueOrDefault(item, lookup.apply(item.path())));
        }
        return new ConfigValues(values);
    }

    private static <T> T valueOrDefault(ConfigItem<T> item, Object value) {
        return item.convert(value).orElse(item.defaultValue());
    }

    /** The value of an item. */
    public <T> T get(ConfigItem<T> item) {
        return item.type().cast(values.get(item.path()));
    }
}
