package dev.sugawa.discordbridge.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordbridge.config.ConfigChange;
import dev.sugawa.discordbridge.config.ConfigException;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import java.nio.file.Path;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

/** ForgeのConfig. Forgeには登録せず, loadとupdateのときだけファイルに触れる. */
public final class ForgeConfigProvider implements ConfigProvider {
    private final ForgeConfigSpec spec = ConfigSpecs.create();
    private final TomlFile file;

    /** Configのディレクトリを渡す. */
    public ForgeConfigProvider(Path configDirectory) {
        file = new TomlFile(configDirectory.resolve("discordbridge-server.toml"));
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

    /** 利用者のコメントを.bakに残さずに消さないよう, 末尾のコメントも直す対象にする. */
    private boolean needsCorrection(TomlDocument document) {
        return document.endsWithComment() || !spec.isCorrect(document.config());
    }

    private void correct(CommentedConfig config) throws ConfigException {
        file.backUp();
        spec.correct(config);
    }

    private static ConfigValues valuesOf(CommentedConfig config) {
        return ConfigValues.read(path -> config.get(path));
    }
}
