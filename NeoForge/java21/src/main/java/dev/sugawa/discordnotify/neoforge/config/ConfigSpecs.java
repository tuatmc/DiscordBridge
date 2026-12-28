package dev.sugawa.discordnotify.neoforge.config;

import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Creates the ModConfigSpec from the ConfigItems. */
final class ConfigSpecs {
    private ConfigSpecs() {}

    /** Creates a spec with all items and comments. */
    static ModConfigSpec create() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        ConfigItems.sectionComments().forEach((path, comment) -> defineSection(builder, path, comment));
        ConfigItems.all().forEach(item -> defineItem(builder, item));
        return builder.build();
    }

    private static void defineSection(ModConfigSpec.Builder builder, List<String> path, String comment) {
        builder.comment(spaced(comment)).push(path).pop(path.size());
    }

    private static <T> void defineItem(ModConfigSpec.Builder builder, ConfigItem<T> item) {
        if (!item.comment().isEmpty()) {
            builder.comment(spaced(item.comment()));
        }
        builder.define(item.path(), item.defaultValue(), item::accepts);
    }

    /** Night Config writes the comment right after the #, so this adds a space. */
    private static String spaced(String comment) {
        return " " + comment;
    }
}
