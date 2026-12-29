package dev.sugawa.discordnotify.config;

/** An item and its new value. */
public final class ConfigChange<T> {
    private final ConfigItem<T> item;
    private final T value;

    /** Takes the item and the value to set. */
    public ConfigChange(ConfigItem<T> item, T value) {
        this.item = item;
        this.value = value;
    }

    /** The item. */
    public ConfigItem<T> item() {
        return item;
    }

    /** The new value. */
    public T value() {
        return value;
    }

    /** Leaves out the value, which can be the bot token. */
    @Override
    public String toString() {
        return "ConfigChange[path=" + String.join(".", item.path()) + "]";
    }
}
