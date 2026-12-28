package dev.sugawa.discordnotify.language;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** The .lang files of Minecraft 1.12.2 and older. */
public final class LangFormat implements LanguageFormat {
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");
    /** With this comment, Forge reads the file as Properties. */
    private static final Pattern PROPERTIES_MARK = Pattern.compile("#\\s*PARSE_ESCAPES\\s*");

    /** ja_JP.lang up to 1.10.2, ja_jp.lang since 1.11. */
    @Override
    public List<String> fileNames(String languageCode) {
        int region = languageCode.indexOf('_') + 1;
        String mixedCase = languageCode.substring(0, region)
                + languageCode.substring(region).toUpperCase(Locale.ROOT);
        return region == 0
                ? Arrays.asList(languageCode + ".lang")
                : Arrays.asList(mixedCase + ".lang", languageCode + ".lang");
    }

    /** Turns %d and %f into %s like vanilla. */
    @Override
    public Map<String, String> parse(InputStream file) throws IOException {
        List<String> lines = readLines(file);
        boolean isProperties =
                lines.stream().anyMatch(line -> PROPERTIES_MARK.matcher(line).matches());
        Map<String, String> translations = isProperties ? parseProperties(lines) : parseLines(lines);
        translations.replaceAll((key, text) -> NUMBER_FORMAT.matcher(text).replaceAll("%$1s"));
        return translations;
    }

    private static List<String> readLines(InputStream file) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(file, StandardCharsets.UTF_8));
        List<String> lines = new ArrayList<>();
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            lines.add(line);
        }
        return lines;
    }

    private static Map<String, String> parseLines(List<String> lines) {
        Map<String, String> translations = new HashMap<>();
        for (String line : lines) {
            int separator = line.indexOf('=');
            if (separator >= 0 && !line.startsWith("#")) {
                translations.put(line.substring(0, separator), line.substring(separator + 1));
            }
        }
        return translations;
    }

    private static Map<String, String> parseProperties(List<String> lines) throws IOException {
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(String.join("\n", lines)));
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid language file", e);
        }
        return properties.stringPropertyNames().stream().collect(Collectors.toMap(key -> key, properties::getProperty));
    }
}
