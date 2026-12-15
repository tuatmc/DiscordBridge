package dev.sugawa.discordbridge.config;

/** 項目と新しい値. */
public record ConfigChange<T>(ConfigItem<T> item, T value) {
    /** 値はBotのトークンのことがあるので出さない. */
    @Override
    public String toString() {
        return "ConfigChange[path=" + String.join(".", item.path()) + "]";
    }
}
