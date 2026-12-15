package dev.sugawa.discordbridge.neoforge.config;

import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** coreの項目の定義から, NeoForgeの定義を作る. */
final class ConfigSpecs {
    private ConfigSpecs() {}

    /** 全ての項目の定義. */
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

    /** Night Configは#の直後に説明を書くので, 空白を足す. */
    private static String spaced(String comment) {
        return " " + comment;
    }
}
