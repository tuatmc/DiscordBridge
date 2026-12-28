package dev.sugawa.discordnotify.command;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigValues;
import java.util.List;
import java.util.Optional;

/** コマンドから使うDiscordNotifyの操作. */
public interface BridgeControl {
    /** 今のConfig. 読む前は空. */
    Optional<ConfigValues> config();

    /** Configを読み直して反映する. */
    void reload() throws ConfigException;

    /** 値を変えて保存し, 反映する. */
    void update(List<ConfigChange<?>> changes) throws ConfigException;

    /** 値を空にする. 通知は消す前の宛先に送る. */
    void remove(ConfigItem<String> item) throws ConfigException;

    /** チャンネル名. 分からなければ空. */
    Optional<String> channelName(String channelId);
}
