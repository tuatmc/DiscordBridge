package dev.sugawa.discordnotify.config;

import java.util.Locale;

/** Types of notifications, in the order of the config. */
public enum NotificationType {
    /** A player joined. */
    PLAYER_JOIN,
    /** A player left. */
    PLAYER_LEAVE,
    /** Chat message. */
    CHAT,
    /** Earned advancement. */
    ADVANCEMENT,
    /** Death. */
    DEATH,
    /** The server started. */
    SERVER_START,
    /** The server stopped. */
    SERVER_STOP,
    /** The settings were reloaded. */
    BOTRELOAD;

    /** The name in the config and in commands. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
