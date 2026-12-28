package dev.sugawa.discordnotify.discord;

import dev.sugawa.discordnotify.ModVersion;

/** DiscordのHTTP APIに送る User-Agent. 形式は DiscordBot ($url, $versionNumber). */
public final class UserAgent {
    /** User-Agent に入れるURL. */
    static final String URL = "https://github.com/tuatmc/DiscordNotify";

    /** User-Agent ヘッダーの値. */
    public static final String VALUE = "DiscordBot (" + URL + ", " + ModVersion.VALUE + ")";

    private UserAgent() {}
}
