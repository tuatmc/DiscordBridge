package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.FileWatcher;
import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Corrects the config with a ModConfigSpec. Returns the values that it read itself, not those of NeoForge. */
public final class NeoForgeConfigProvider implements ConfigProvider {
    private static final String FILE_NAME = "discordnotify-server.toml";

    private final Path path;
    private final TomlFile file;
    private final ModContainer container;
    private final ModConfigSpec spec = ConfigSpecs.create();
    private boolean registered;

    /** Registers the config with NeoForge if the file can be read, else after the first load that succeeds. */
    public NeoForgeConfigProvider(Path configDirectory, ModContainer container) {
        this.path = configDirectory.resolve(FILE_NAME);
        this.file = new TomlFile(path);
        this.container = container;
        registerIfReadable();
    }

    @Override
    public ConfigValues load() throws ConfigException {
        CommentedConfig config = file.exists() ? readCorrected() : createDefault();
        registerOnce();
        return valuesOf(config);
    }

    @Override
    public ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException {
        TomlDocument document = file.read();
        CommentedConfig config = document.config();
        if (document.endsWithComment() || !spec.isCorrect(config)) {
            file.backUp();
        }
        InvalidValues.warn(config, FILE_NAME);
        spec.correct(config);
        changes.forEach(change -> config.set(change.item().path(), change.value()));
        file.write(config);
        return valuesOf(config);
    }

    private void registerIfReadable() {
        try {
            load();
        } catch (ConfigException e) {
            // The next load reports it
        }
    }

    private CommentedConfig readCorrected() throws ConfigException {
        CommentedConfig config = file.read().config();
        if (!spec.isCorrect(config)) {
            file.backUp();
            InvalidValues.warn(config, FILE_NAME);
            spec.correct(config);
            file.write(config);
        }
        return config;
    }

    private CommentedConfig createDefault() throws ConfigException {
        CommentedConfig config = TomlText.emptyConfig();
        spec.correct(config);
        file.write(config);
        return config;
    }

    /** NeoForge replaces a file that it cannot read, so this registers only what it reads as correct. */
    private void registerOnce() throws ConfigException {
        if (registered || !spec.isCorrect(file.readUnchanged())) {
            return;
        }
        registered = true;
        container.registerConfig(ModConfig.Type.STARTUP, spec, FILE_NAME);
        ignoreEditsWhileRunning();
    }

    /** Does nothing on an edit. removeWatch would also stop the watching for other mods. */
    private void ignoreEditsWhileRunning() {
        FileWatcher.defaultInstance().setWatch(path, () -> {});
    }

    private static ConfigValues valuesOf(CommentedConfig config) {
        return ConfigValues.read(config::get);
    }
}
