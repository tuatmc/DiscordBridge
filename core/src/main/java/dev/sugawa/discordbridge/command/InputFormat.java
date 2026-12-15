package dev.sugawa.discordbridge.command;

import java.util.regex.Pattern;

/** コマンドで受け取る値の形式. */
enum InputFormat {
    /** 言語. ファイル名に使われるので文字を絞る. */
    LANGUAGE(
            "[A-Za-z0-9_-]+",
            "Invalid language. Use letters, digits, \"-\" and \"_\" only, for example en-US or ja-JP."),
    /** Botのトークン. */
    BOT_TOKEN(
            "[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+",
            "Invalid bot token. Copy the token from the \"Bot\" page of the Discord Developer Portal"
                    + " and enter it without quotes or \"Bot \". It has three parts separated by \".\"."),
    /** DiscordのチャンネルID (snowflake). */
    CHANNEL_ID(
            "[0-9]{17,19}",
            "Invalid channel ID. It is a number of 17 to 19 digits."
                    + " Turn on Developer Mode in Discord, right-click the channel and select \"Copy Channel ID\".");

    private final Pattern pattern;
    private final String advice;

    InputFormat(String regex, String advice) {
        this.pattern = Pattern.compile(regex);
        this.advice = advice;
    }

    /** 形式に合うか. */
    boolean matches(String value) {
        return pattern.matcher(value).matches();
    }

    /** 合わないときの直し方. */
    String advice() {
        return advice;
    }
}
