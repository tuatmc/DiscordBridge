package dev.sugawa.discordnotify.command;

import java.util.regex.Pattern;

/** Formats of the values that commands take. */
enum InputFormat {
    /** Language. Limited to few characters, because it is used as a file name. */
    LANGUAGE(
            "[A-Za-z0-9_-]+",
            "Invalid language. Use letters, digits, \"-\" and \"_\" only, for example en-US or ja-JP."),
    /** Bot token. */
    BOT_TOKEN(
            "[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+",
            "Invalid bot token. Copy the token from the \"Bot\" page of the Discord Developer Portal"
                    + " and enter it without quotes or \"Bot \". It has three parts separated by \".\"."),
    /** Discord channel ID (snowflake). */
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

    /** Does the value have this format? */
    boolean matches(String value) {
        return pattern.matcher(value).matches();
    }

    /** What to do if it does not. */
    String advice() {
        return advice;
    }
}
