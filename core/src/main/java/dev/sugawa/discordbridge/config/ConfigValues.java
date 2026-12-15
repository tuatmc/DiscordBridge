package dev.sugawa.discordbridge.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** 全ての項目の値. 不変. */
public final class ConfigValues {
    private final Map<List<String>, Object> values;

    private ConfigValues(Map<List<String>, Object> values) {
        this.values = Map.copyOf(values);
    }

    /** lookupにパスを渡して全ての項目を読む. 無い値と受け付けない値は既定値にする. */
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

    /** 項目の値. */
    public <T> T get(ConfigItem<T> item) {
        return item.type().cast(values.get(item.path()));
    }
}
