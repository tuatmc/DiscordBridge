package dev.sugawa.discordnotify.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigSpec.CorrectionAction;
import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

/** Corrects the config with a ForgeConfigSpec. Forge does not know the file, so only load and update touch it. */
public final class ForgeConfigProvider implements ConfigProvider {
    private static final String FILE_NAME = "discordnotify-server.toml";

    private final ForgeConfigSpec spec = ConfigSpecs.create();
    private final TomlFile file;

    /** Takes the directory of the config. */
    public ForgeConfigProvider(Path configDirectory) {
        file = new TomlFile(configDirectory.resolve(FILE_NAME));
    }

    @Override
    public ConfigValues load() throws ConfigException {
        TomlDocument document = file.read();
        if (needsCorrection(document)) {
            correct(document.config());
            file.write(document.config());
        }
        return valuesOf(document.config());
    }

    @Override
    public ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException {
        TomlDocument document = file.read();
        CommentedConfig config = document.config();
        if (needsCorrection(document)) {
            correct(config);
        }
        for (ConfigChange<?> change : changes) {
            config.set(change.item().path(), change.value());
        }
        file.write(config);
        return valuesOf(config);
    }

    /** A comment at the end counts too, because writing the file drops it. The .bak keeps it. */
    private boolean needsCorrection(TomlDocument document) {
        return document.endsWithComment() || !spec.isCorrect(document.config());
    }

    /** Forge keeps unknown names that have a dot, so this removes them by their exact name. */
    private void correct(CommentedConfig config) throws ConfigException {
        file.backUp();
        InvalidValues.warn(config, FILE_NAME);
        spec.correct(config, (action, path, oldValue, newValue) -> {
            if (action == CorrectionAction.REMOVE) {
                config.remove(path);
            }
        });
    }

    private static ConfigValues valuesOf(CommentedConfig config) {
        return ConfigValues.read(path -> config.get(path));
    }
}
