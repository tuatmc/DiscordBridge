package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.file.FileWatcher;
import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForgeのConfigのファイルを読み書きする. 値はNeoForgeからでなく, 自分で読んだものを返す. */
public final class NeoForgeConfigProvider implements ConfigProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final String FILE_NAME = "discordbridge-server.toml";

    private final Path path;
    private final TomlFile file;
    private final ModContainer container;
    private final ModConfigSpec spec = ConfigSpecs.create();
    private boolean registered;

    /** ファイルを読めれば, NeoForgeに登録する. 読めなければ, 後でloadが成功したときに登録する. */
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
        warnInvalidValues(config);
        spec.correct(config);
        changes.forEach(change -> config.set(change.item().path(), change.value()));
        file.write(config);
        return valuesOf(config);
    }

    private void registerIfReadable() {
        try {
            load();
        } catch (ConfigException e) {
            // 理由は次のloadが投げる
        }
    }

    private CommentedConfig readCorrected() throws ConfigException {
        CommentedConfig config = file.read().config();
        if (!spec.isCorrect(config)) {
            file.backUp();
            warnInvalidValues(config);
            spec.correct(config);
            file.write(config);
        }
        return config;
    }

    private static void warnInvalidValues(CommentedConfig config) {
        for (ConfigItem<?> item : ConfigItems.all()) {
            Object value = config.get(item.path());
            if (value != null && !item.accepts(value)) {
                LOGGER.warn(
                        "{} in {} has an invalid value, using the default", String.join(".", item.path()), FILE_NAME);
            }
        }
    }

    private CommentedConfig createDefault() throws ConfigException {
        CommentedConfig config = TomlText.emptyConfig();
        spec.correct(config);
        file.write(config);
        return config;
    }

    /** 標準は, 読めないファイルを消して作り直すので, 標準と同じ読み方で正しいと分かるときだけ登録する. */
    private void registerOnce() throws ConfigException {
        if (registered || !spec.isCorrect(file.readUnchanged())) {
            return;
        }
        registered = true;
        container.registerConfig(ModConfig.Type.STARTUP, spec, FILE_NAME);
        ignoreEditsWhileRunning();
    }

    /** removeWatchはほかのModのConfigの監視まで止めるので, 処理を空にする. */
    private void ignoreEditsWhileRunning() {
        FileWatcher.defaultInstance().setWatch(path, () -> {});
    }

    private static ConfigValues valuesOf(CommentedConfig config) {
        return ConfigValues.read(config::get);
    }
}
