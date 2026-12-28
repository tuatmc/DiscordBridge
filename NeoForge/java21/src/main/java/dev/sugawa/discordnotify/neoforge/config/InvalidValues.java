package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Warns about items and tables that get their defaults. Shows only names, because a value can be the token. */
final class InvalidValues {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private InvalidValues() {}

    /** Takes the config before the correction. */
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
