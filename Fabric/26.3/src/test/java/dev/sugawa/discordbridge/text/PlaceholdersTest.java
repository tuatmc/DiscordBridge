package dev.sugawa.discordbridge.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PlaceholdersTest {
    @Test
    void leavesUnknownAndMalformedPlaceholders() {
        String template = "${unknown} ${a-b} ${名前} ${} $a ${${a} ${a";
        assertEquals("${unknown} ${a-b} ${名前} ${} $a ${1 ${a", Placeholders.expand(template, Map.of("a", "1")));
    }

    @Test
    void doesNotExpandReplacedValues() {
        Map<String, String> variables = Map.of("a", "${b} $1 \\", "b", "x");
        assertEquals("${b} $1 \\x", Placeholders.expand("${a}${b}", variables));
    }

    @Test
    void escapesOnlyJsonValues() {
        Map<String, String> variables = Map.of("a", "\"\\\n§あ");
        assertEquals("{\"k\": \"\\\"\\\\\\u000a§あ\"}", Placeholders.expandJson("{\"k\": \"${a}\"}", variables));
    }
}
