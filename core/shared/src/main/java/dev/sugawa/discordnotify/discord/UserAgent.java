package dev.sugawa.discordnotify.discord;

/** The User-Agent for the Discord HTTP API: DiscordBot ($url, $versionNumber). */
public final class UserAgent {
    private static final String URL = "https://github.com/tuatmc/DiscordNotify";

    private UserAgent() {}

    /** The value of the header for a version of the mod. */
    public static String of(String modVersion) {
        return "DiscordBot (" + URL + ", " + modVersion + ")";
    }
}
