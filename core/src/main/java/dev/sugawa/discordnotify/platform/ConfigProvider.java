package dev.sugawa.discordnotify.platform;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigValues;
import java.util.List;

/** Configのファイルの読み書き. ランタイムごとに実装する. */
public interface ConfigProvider {
    /** ファイルを読み, 欠けた項目を補って書き, 値を返す. 無ければ既定値で作る. tomlとして読めなければファイルを変えずに投げる. */
    ConfigValues load() throws ConfigException;

    /** ファイルを読み直し, changesの項目だけを変えて書き, 書いた後の全ての値を返す. 読めなければ何も変えずに投げる. */
    ConfigValues update(List<ConfigChange<?>> changes) throws ConfigException;
}
