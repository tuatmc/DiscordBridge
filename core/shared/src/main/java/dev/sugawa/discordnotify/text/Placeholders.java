package dev.sugawa.discordnotify.text;

import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Replaces ${alphanumeric}. */
public final class Placeholders {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([0-9a-zA-Z]*)}");

    private Placeholders() {}

    /**
     * Replaces each ${T} in s with mp.get(T).
     * Keeps names that mp lacks and anything that is not ${alphanumeric}.
     * Does not replace ${T} inside of replaced values.
     */
    public static String expand(String s, Map<String, String> mp) {
        return expand(s, mp, UnaryOperator.identity());
    }

    /**
     * Like expand, but escapes the values for JSON strings.
     * ${T} has to be inside of a JSON string ("...").
     */
    public static String expandJson(String s, Map<String, String> mp) {
        return expand(s, mp, Placeholders::escapeJson);
    }

    private static String expand(String s, Map<String, String> mp, UnaryOperator<String> escape) {
        Matcher placeholder = PLACEHOLDER.matcher(s);
        StringBuffer out = new StringBuffer(s.length());
        while (placeholder.find()) {
            String value = mp.get(placeholder.group(1));
            placeholder.appendReplacement(
                    out, Matcher.quoteReplacement(value == null ? placeholder.group() : escape.apply(value)));
        }
        return placeholder.appendTail(out).toString();
    }

    private static String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c == '"' || c == '\\') {
                escaped.append('\\').append(c);
            } else if (c < 0x20) {
                escaped.append(String.format("\\u%04x", (int) c));
            } else {
                escaped.append(c);
            }
        }
        return escaped.toString();
    }
}
