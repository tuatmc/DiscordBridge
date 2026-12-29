package dev.sugawa.discordnotify.notification;

/** A player to notify about. */
public final class PlayerInfo {
    private final String name;
    private final String displayName;

    /** Takes the profile name and the display name. */
    public PlayerInfo(String name, String displayName) {
        this.name = name;
        this.displayName = displayName;
    }

    /** The profile name. */
    public String name() {
        return name;
    }

    /** The display name. */
    public String displayName() {
        return displayName;
    }
}
