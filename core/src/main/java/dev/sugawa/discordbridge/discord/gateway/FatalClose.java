package dev.sugawa.discordbridge.discord.gateway;

import java.util.Arrays;
import java.util.Optional;

/** Discordが再接続しないよう定めている切断. */
enum FatalClose {
    /** トークンの誤り. */
    AUTHENTICATION_FAILED(
            4004,
            "the bot token is incorrect",
            "Copy the token from the Bot page of https://discord.com/developers/applications and run"
                    + " \"discordbridge bottoken set <token>\" on the server console,"
                    + " or in the game if minecraft.allow_player_setup_bot_token is true."),
    /** シャードの誤り. */
    INVALID_SHARD(4010, "the shard is invalid", Remedies.REPORT),
    /** シャードが必要. */
    SHARDING_REQUIRED(
            4011,
            "the bot is in too many Discord servers",
            "DiscordBridge does not support sharding. Use a separate bot for this Minecraft server."),
    /** APIのバージョンの誤り. */
    INVALID_API_VERSION(4012, "the API version is no longer supported", Remedies.REPORT),
    /** Intentの誤り. */
    INVALID_INTENTS(4013, "the intents are invalid", Remedies.REPORT),
    /** Intentの未許可. */
    DISALLOWED_INTENTS(
            4014,
            "the Message Content Intent is not enabled for the bot",
            "Enable \"Message Content Intent\" on the Bot page of https://discord.com/developers/applications"
                    + " and run \"discordbridge reload\".");

    private final int code;
    private final String cause;
    private final String remedy;

    FatalClose(int code, String cause, String remedy) {
        this.code = code;
        this.cause = cause;
        this.remedy = remedy;
    }

    /** 切断コードに当たるもの. 再接続してよいコードなら空. */
    static Optional<FatalClose> of(int code) {
        return Arrays.stream(values()).filter(close -> close.code == code).findFirst();
    }

    /** 理由と対処. */
    String message() {
        return "Discord closed the connection because " + cause + " (code " + code + "). " + remedy;
    }

    private static final class Remedies {
        private static final String REPORT = "This is a problem in DiscordBridge. Update it, or report the problem.";
    }
}
