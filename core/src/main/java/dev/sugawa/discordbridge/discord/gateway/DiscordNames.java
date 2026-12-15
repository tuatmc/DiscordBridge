package dev.sugawa.discordbridge.discord.gateway;

import java.util.Optional;

/** DiscordのIDから名前を引く表. 知らないIDは空. どのスレッドから使ってもよい. */
public interface DiscordNames {
    /** サーバー名. */
    Optional<String> guild(String guildId);

    /** チャンネル名. */
    Optional<String> channel(String channelId);

    /** ロール名. */
    Optional<String> role(String roleId);
}
