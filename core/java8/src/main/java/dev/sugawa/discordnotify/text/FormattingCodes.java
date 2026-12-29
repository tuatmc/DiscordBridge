package dev.sugawa.discordnotify.text;

import java.util.regex.Pattern;

/** The codes for colors and styles in texts of old versions of Minecraft. */
public final class FormattingCodes {
    private static final Pattern CODE = Pattern.compile("(?i)\\u00a7[0-9a-fk-or]");

    private FormattingCodes() {}

    /** Removes all codes. */
    public static String remove(String text) {
        return CODE.matcher(text).replaceAll("");
    }
}
