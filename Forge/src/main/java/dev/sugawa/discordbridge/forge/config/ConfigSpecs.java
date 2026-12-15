package dev.sugawa.discordbridge.forge.config;

import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import java.util.List;
import java.util.function.Predicate;
import net.minecraftforge.common.ForgeConfigSpec;

/** ConfigItemsからForgeConfigSpecを作る. */
final class ConfigSpecs {
    private ConfigSpecs() {}

    /** 全ての項目と説明を持つ定義を作る. */
    static ForgeConfigSpec create() {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        ConfigItems.sectionComments().forEach((path, comment) -> describeSection(builder, path, comment));
        ConfigItems.all().forEach(item -> define(builder, item));
        return builder.build();
    }

    private static void describeSection(ForgeConfigSpec.Builder builder, List<String> path, String comment) {
        addComment(builder, comment);
        builder.push(path).pop(path.size());
    }

    private static <T> void define(ForgeConfigSpec.Builder builder, ConfigItem<T> item) {
        addComment(builder, item.comment());
        Predicate<Object> validator = item::accepts;
        builder.define(item.path(), item.defaultValue(), validator);
    }

    private static void addComment(ForgeConfigSpec.Builder builder, String comment) {
        if (!comment.isEmpty()) {
            builder.comment(" " + comment);
        }
    }
}
