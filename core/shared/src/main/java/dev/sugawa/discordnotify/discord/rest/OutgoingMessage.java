package dev.sugawa.discordnotify.discord.rest;

/** A message for Discord. */
public final class OutgoingMessage {
    private final DiscordTarget target;
    private final String json;

    /** json has the format of the Discord API. */
    public OutgoingMessage(DiscordTarget target, String json) {
        this.target = target;
        this.json = json;
    }

    /** The destination. */
    public DiscordTarget target() {
        return target;
    }

    /** The content. */
    public String json() {
        return json;
    }
}
