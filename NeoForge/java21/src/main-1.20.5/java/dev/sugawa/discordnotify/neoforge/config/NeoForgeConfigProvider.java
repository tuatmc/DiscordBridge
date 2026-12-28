package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.ConfigSpec.CorrectionListener;
import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Corrects the config with a ModConfigSpec. Does not register it with NeoForge, because the methods for that change
 * in this range, and some versions of Night Config then keep a stopped server running.
 */
public final class NeoForgeConfigProvider implements ConfigProvider {
    private static final String FILE_NAME = "discordnotify-server.toml";

    private final TomlFile file;
    private final ModConfigSpec spec = ConfigSpecs.create();

    /** Takes the directory of the config. The container is only needed for newer versions. */
    public NeoForgeConfigProvider(Path configDirectory, ModContainer container) {
        this.file = new TomlFile(configDirectory.resolve(FILE_NAME));
    }

    @Override
    public ConfigValues load() throws ConfigException {
        boolean exists = file.exists();
        CommentedConfig config = exists ? file.read().config() : TomlText.emptyConfig();
        if (correct(config)) {
            if (exists) {
                file.backUp();
            }
            file.write(config);
        }
        return valuesOf(config);
    }

    @Override
    public ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException {
        TomlDocument document = file.read();
        CommentedConfig config = document.config();
        if (correct(config) || document.endsWithComment()) {
            file.backUp();
        }
        changes.forEach(change -> config.set(change.item().path(), change.value()));
        file.write(config);
        return valuesOf(config);
    }

    /** Was something wrong? The number that ModConfigSpec returns does not count comments. */
    private boolean correct(CommentedConfig config) {
        InvalidValues.warn(config, FILE_NAME);
        AtomicBoolean corrected = new AtomicBoolean();
        CorrectionListener listener = (action, path, oldValue, newValue) -> corrected.set(true);
        spec.correct(config, listener, listener);
        return corrected.get();
    }

    private static ConfigValues valuesOf(CommentedConfig config) {
        return ConfigValues.read(config::get);
    }
}
