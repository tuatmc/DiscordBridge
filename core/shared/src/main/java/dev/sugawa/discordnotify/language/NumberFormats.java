package dev.sugawa.discordnotify.language;

import java.util.regex.Pattern;

/** Number formats such as %d in language files. */
final class NumberFormats {
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");

    private NumberFormats() {}

    /** Turns %d and %f into %s like vanilla. */
    static String toText(String translation) {
        return NUMBER_FORMAT.matcher(translation).replaceAll("%$1s");
    }
}
