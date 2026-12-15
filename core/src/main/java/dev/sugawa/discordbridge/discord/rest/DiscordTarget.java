package dev.sugawa.discordbridge.discord.rest;

import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import java.util.Optional;

/** 送信に使うBotと送信先のチャンネル. */
public record DiscordTarget(String botToken, String channelId) {
    /** Configの宛先. トークンかチャンネルIDが空なら空. */
    public static Optional<DiscordTarget> from(ConfigValues config) {
        DiscordTarget target = new DiscordTarget(config.get(ConfigItems.BOT_TOKEN), config.get(ConfigItems.CHANNEL_ID));
        return target.botToken.isEmpty() || target.channelId.isEmpty() ? Optional.empty() : Optional.of(target);
    }

    /** トークンを出さない. */
    @Override
    public String toString() {
        return "DiscordTarget[channelId=" + channelId + "]";
    }
}
