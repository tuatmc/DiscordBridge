package dev.sugawa.discordnotify.language;

import java.util.Map;
import java.util.Optional;

/** Translations of the selected language and English. */
public final class Translations {
    private final Map<String, String> selected;
    private final Map<String, String> english;

    /** Takes the selected language and English. */
    public Translations(Map<String, String> selected, Map<String, String> english) {
        this.selected = selected;
        this.english = english;
    }

    /** The selected language. Empty for English. */
    public Map<String, String> selected() {
        return selected;
    }

    /** English. */
    public Map<String, String> english() {
        return english;
    }

    /** Looks in the selected language, then in English. */
    public Optional<String> find(String key) {
        String translation = selected.get(key);
        return Optional.ofNullable(translation != null ? translation : english.get(key));
    }
}
