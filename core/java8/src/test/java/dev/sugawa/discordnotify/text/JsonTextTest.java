package dev.sugawa.discordnotify.text;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.sugawa.discordnotify.language.Translations;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JsonTextTest {
    private static final Map<String, String> ENGLISH =
            map("death.attack.mob.item", "%1$s was slain by %2$s using %3$s", "chat.square_brackets", "[%s]");
    private static final Map<String, String> JAPANESE = map(
            "death.attack.mob.item", "%1$sは%3$sを持った%2$sに殺害された",
            "entity.minecraft.zombie", "ゾンビ",
            "key.jump", "ジャンプ");

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '`',
            value = {
                "\"plain\" | plain",
                "3 | 3",
                "[\"a\", {\"text\": \"b\", \"extra\": [\"c\", [\"d\"]]}, true] | abcdtrue",
                "{\"text\": \"\", \"extra\": [{\"text\": \"a\", \"color\": \"red\"}]} | a",
                "{\"translate\": \"chat.square_brackets\", \"with\": [1]} | [1]",
                "{\"translate\": \"unknown\"} | unknown",
                "{\"translate\": \"unknown\", \"fallback\": \"<%s>\", \"with\": [\"a\"]} | <a>",
                "{\"translate\": \"chat.square_brackets\", \"fallback\": \"<%s>\", \"with\": [\"a\"]} | [a]",
                "{\"keybind\": \"key.jump\"} | ジャンプ",
                "{\"keybind\": \"key.other\"} | key.other",
                "{\"selector\": \"@a\", \"extra\": [\"!\"]} | @a!",
                "{\"score\": {\"name\": \"Steve\", \"objective\": \"kills\", \"value\": \"5\"}} | 5",
                "{\"score\": {\"name\": \"Steve\", \"objective\": \"kills\"}} | ``",
                "{\"nbt\": \"a.b\", \"entity\": \"@s\", \"extra\": [\"x\"]} | x",
                "null | ``"
            })
    void rendersEveryKindOfContent(String json, String text) {
        assertEquals(text, JsonText.render(json, new Translations(JAPANESE, ENGLISH)));
    }

    @Test
    void translatesNestedArguments() {
        String json = "{\"translate\": \"death.attack.mob.item\", \"with\": ["
                + "{\"text\": \"[\", \"extra\": [\"Steve\", \"]\"], \"insertion\": \"Steve\"},"
                + "{\"translate\": \"entity.minecraft.zombie\"},"
                + "{\"translate\": \"chat.square_brackets\", \"with\": [{\"text\": \"剣\"}]}]}";
        assertEquals("[Steve]は[剣]を持ったゾンビに殺害された", JsonText.render(json, new Translations(JAPANESE, ENGLISH)));
        assertEquals(
                "[Steve] was slain by entity.minecraft.zombie using [剣]",
                JsonText.render(json, new Translations(Collections.emptyMap(), ENGLISH)));
    }
}
