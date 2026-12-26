package dev.sugawa.discordbridge.language;

import java.util.Locale;

/** Minecraftの世代ごとの言語ファイル形式. */
public enum LanguageFormat {
    /** 現行のJSON形式. */
    JSON("json"),
    /** 1.7.10などのUTF-8のkey=value形式. */
    LEGACY_LANG("lang");

    private final String extension;

    /** ファイルの拡張子を指定する. */
    LanguageFormat(String extension) {
        this.extension = extension;
    }

    /** キャッシュとリソースの拡張子. */
    public String extension() {
        return extension;
    }

    /** Mojangのアセット名. 1.7.10では地域コードが大文字になっている. */
    public String resourceName(String code) {
        String name = code;
        int separator = code.indexOf('_');
        if (this == LEGACY_LANG && separator >= 0) {
            name = code.substring(0, separator + 1)
                    + code.substring(separator + 1).toUpperCase(Locale.ROOT);
        }
        return name + "." + extension;
    }
}
