package dev.sugawa.discordnotify.discord.rest;

import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import java.util.Objects;
import java.util.Optional;

/** The bot that sends, and the channel it sends to. */
public final class DiscordTarget {
    private final String botToken;
    private final String channelId;

    /** Takes the token and the channel ID. */
    public DiscordTarget(String botToken, String channelId) {
        this.botToken = botToken;
        this.channelId = channelId;
    }

    /** The destination in the config. Empty if the token or the channel ID is empty. */
    public static Optional<DiscordTarget> from(ConfigValues config) {
        DiscordTarget target = new DiscordTarget(config.get(ConfigItems.BOT_TOKEN), config.get(ConfigItems.CHANNEL_ID));
        return target.botToken.isEmpty() || target.channelId.isEmpty() ? Optional.empty() : Optional.of(target);
    }

    /** The bot token. */
    public String botToken() {
        return botToken;
    }

    /** The channel ID. */
    public String channelId() {
        return channelId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DiscordTarget
                && botToken.equals(((DiscordTarget) other).botToken)
                && channelId.equals(((DiscordTarget) other).channelId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(botToken, channelId);
    }

    /** Leaves out the token. */
    @Override
    public String toString() {
        return "DiscordTarget[channelId=" + channelId + "]";
    }
}
