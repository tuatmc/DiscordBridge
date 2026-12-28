package dev.sugawa.discordnotify.discord.gateway;

import java.util.Optional;

/** Finds names by Discord ID. Empty for unknown IDs. Safe to use from any thread. */
public interface DiscordNames {
    /** The name of a server. */
    Optional<String> guild(String guildId);

    /** The name of a channel. */
    Optional<String> channel(String channelId);

    /** The name of a role. */
    Optional<String> role(String roleId);
}
