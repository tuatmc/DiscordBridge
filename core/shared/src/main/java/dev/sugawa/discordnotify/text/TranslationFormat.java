package dev.sugawa.discordnotify.text;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Replaces %s, %1$s and %% in translations. */
public final class TranslationFormat {
    private static final Pattern SPECIFIER = Pattern.compile("%%|%(?:0*(\\d{1,9})\\$)?s");

    private TranslationFormat() {}

    /** Inserts the arguments. Like vanilla, returns the template if it is malformed or an argument is missing. */
    public static String format(String template, List<String> args) {
        StringBuilder formatted = new StringBuilder(template.length());
        Matcher specifier = SPECIFIER.matcher(template);
        int position = 0;
        int nextArgument = 0;
        while (specifier.find()) {
            formatted.append(template, position, specifier.start());
            if (hasPercent(template, position, specifier.start())) {
                return template;
            }
            position = specifier.end();
            if (specifier.group().equals("%%")) {
                formatted.append('%');
                continue;
            }
            int index = specifier.group(1) == null ? nextArgument++ : Integer.parseInt(specifier.group(1)) - 1;
            if (index < 0 || index >= args.size()) {
                return template;
            }
            formatted.append(args.get(index));
        }
        return hasPercent(template, position, template.length())
                ? template
                : formatted.append(template, position, template.length()).toString();
    }

    private static boolean hasPercent(String template, int start, int end) {
        return template.substring(start, end).indexOf('%') >= 0;
    }
}
