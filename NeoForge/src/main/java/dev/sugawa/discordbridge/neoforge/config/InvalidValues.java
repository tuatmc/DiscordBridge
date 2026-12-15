package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 既定値に直す項目と節の警告. 値はトークンを含みうるので, 名前だけを出す. */
final class InvalidValues {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private InvalidValues() {}

    /** 直す前のconfigを渡す. */
    static void warn(CommentedConfig config, String fileName) {
        Set<String> names = new LinkedHashSet<>();
        ConfigItems.all().forEach(item -> collect(config, item, names));
        names.forEach(name -> LOGGER.warn("{} in {} has an invalid value, using the default", name, fileName));
    }

    private static void collect(CommentedConfig config, ConfigItem<?> item, Set<String> names) {
        int length = item.path().size();
        for (int depth = 1; depth <= length; depth++) {
            List<String> path = item.path().subList(0, depth);
            Object value = config.get(path);
            boolean valid = depth == length ? item.accepts(value) : value instanceof CommentedConfig;
            if (value != null && !valid) {
                names.add(String.join(".", path));
                return;
            }
        }
    }
}
