package dev.sugawa.discordnotify.language;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/** The format of the language files of a Minecraft version. */
public interface LanguageFormat {
    /** The file names for a code such as ja_jp, in the order to try. */
    List<String> fileNames(String languageCode);

    /** Reads a language file. */
    Map<String, String> parse(InputStream file) throws IOException;
}
