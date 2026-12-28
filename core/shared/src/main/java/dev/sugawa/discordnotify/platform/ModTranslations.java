package dev.sugawa.discordnotify.platform;

import java.util.Map;

/** Translations in mods. Implemented for each loader. */
public interface ModTranslations {
    /**
     * Merges the language files assets/(any)/lang of all mods for languageCode. Empty if there are none.
     * Called from the language thread. Logs and skips broken files.
     */
    Map<String, String> load(String languageCode);
}
