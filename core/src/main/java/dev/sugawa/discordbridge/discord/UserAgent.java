package dev.sugawa.discordbridge.discord;

import dev.sugawa.discordbridge.ModVersion;

/** DiscordのHTTP APIに送る User-Agent. 形式は DiscordBot ($url, $versionNumber). */
public final class UserAgent {
    /** User-Agent に入れるURL. */
    static final String URL = "https://github.com/tuatmc/DiscordBridge";

    /** User-Agent ヘッダーの値. */
    public static final String VALUE = "DiscordBot (" + URL + ", " + ModVersion.VALUE + ")";

    private UserAgent() {}
}
