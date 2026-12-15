package dev.sugawa.discordbridge.text;

import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ${英数字} の置き換え. */
public final class Placeholders {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([0-9a-zA-Z]*)}");

    private Placeholders() {}

    /**
     * s 中の ${T} を mp.get(T) に置き換えた文字列を返す.
     * mp に無い名前や, 形式が ${英数字} でない部分はそのまま残す.
     * 置き換えた値の中にある ${T} は置き換えない.
     */
    public static String expand(String s, Map<String, String> mp) {
        return expand(s, mp, UnaryOperator.identity());
    }

    /**
     * expand と同じだが, 値をJSONの文字列としてエスケープしてから置き換える.
     * ${T} はJSONの文字列 ("...") の中に書く.
     */
    public static String expandJson(String s, Map<String, String> mp) {
        return expand(s, mp, Placeholders::escapeJson);
    }

    private static String expand(String s, Map<String, String> mp, UnaryOperator<String> escape) {
        return PLACEHOLDER.matcher(s).replaceAll(placeholder -> {
            String value = mp.get(placeholder.group(1));
            return Matcher.quoteReplacement(value == null ? placeholder.group() : escape.apply(value));
        });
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
