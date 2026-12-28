package dev.sugawa.discordnotify.discord.gateway;

import java.util.Arrays;
import java.util.Optional;

/** Closes after which Discord forbids to reconnect. */
enum FatalClose {
    /** Wrong token. */
    AUTHENTICATION_FAILED(
            4004,
            "the bot token is incorrect",
            "Copy the token from the Bot page of https://discord.com/developers/applications and run"
                    + " \"discordnotify bottoken set <token>\" on the server console,"
                    + " or in the game if minecraft.allow_player_setup_bot_token is true."),
    /** Invalid shard. */
    INVALID_SHARD(4010, "the shard is invalid", Remedies.REPORT),
    /** Sharding is required. */
    SHARDING_REQUIRED(
            4011,
            "the bot is in too many Discord servers",
            "DiscordNotify does not support sharding. Use a separate bot for this Minecraft server."),
    /** Invalid API version. */
    INVALID_API_VERSION(4012, "the API version is no longer supported", Remedies.REPORT),
    /** Invalid intents. */
    INVALID_INTENTS(4013, "the intents are invalid", Remedies.REPORT),
    /** Intents that are not enabled. */
    DISALLOWED_INTENTS(
            4014,
            "the Message Content Intent is not enabled for the bot",
            "Enable \"Message Content Intent\" on the Bot page of https://discord.com/developers/applications"
                    + " and run \"discordnotify reload\".");

    private final int code;
    private final String cause;
    private final String remedy;

    FatalClose(int code, String cause, String remedy) {
        this.code = code;
        this.cause = cause;
        this.remedy = remedy;
    }

    /** The entry for a close code. Empty if reconnecting is allowed. */
    static Optional<FatalClose> of(int code) {
        return Arrays.stream(values()).filter(close -> close.code == code).findFirst();
    }

    /** The reason and the remedy. */
    String message() {
        return "Discord closed the connection because " + cause + " (code " + code + "). " + remedy;
    }

    private static final class Remedies {
        private static final String REPORT = "This is a problem in DiscordNotify. Update it, or report the problem.";
    }
}
