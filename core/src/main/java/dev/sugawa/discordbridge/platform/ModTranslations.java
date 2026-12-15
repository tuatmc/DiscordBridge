package dev.sugawa.discordbridge.platform;

import java.util.Map;

/** Modが持つ翻訳. ランタイムごとに実装する. */
public interface ModTranslations {
    /**
     * 全Modの assets/(任意)/lang/(languageCode).json をまとめて返す. 無ければ空.
     * 言語スレッドから呼ばれる. 壊れたファイルは飛ばしてログに出す.
     */
    Map<String, String> load(String languageCode);
}
