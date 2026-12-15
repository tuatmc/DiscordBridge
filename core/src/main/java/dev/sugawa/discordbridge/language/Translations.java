package dev.sugawa.discordbridge.language;

import java.util.Map;
import java.util.Optional;

/** 選んだ言語と英語の翻訳. */
public record Translations(Map<String, String> selected, Map<String, String> english) {
    /** 選んだ言語, 英語の順に探す. */
    public Optional<String> find(String key) {
        return Optional.ofNullable(selected.get(key)).or(() -> Optional.ofNullable(english.get(key)));
    }
}
