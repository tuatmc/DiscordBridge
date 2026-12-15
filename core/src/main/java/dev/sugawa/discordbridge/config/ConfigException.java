package dev.sugawa.discordbridge.config;

/** Configのファイルを読み書きできない. */
public final class ConfigException extends Exception {
    private static final long serialVersionUID = 1L;

    /** 理由と原因を渡す. */
    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
