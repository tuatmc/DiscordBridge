package dev.sugawa.discordnotify.config;

/** The config file cannot be read or written. */
public final class ConfigException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Takes the reason and the cause. */
    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
