package dev.sugawa.discordnotify.text;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class TranslationFormatTest {
    private static final List<String> ARGS = Arrays.asList("a", "$1 %s \\");

    @Test
    void embedsArguments() {
        assertEquals("a <$1 %s \\>", TranslationFormat.format("%s <%s>", ARGS));
        assertEquals("$1 %s \\ a a %s", TranslationFormat.format("%2$s %s %01$s %%s", ARGS));
    }

    @Test
    void keepsTemplatesWithMissingArgumentsOrBrokenSpecifiers() {
        for (String template : Arrays.asList(
                "%s %s %s",
                "%3$s", "%0$s", "%99999999999$s", "%s %d", "100% %s", "%s 100%", "%%%", "%1$%", "%1$", "% s")) {
            assertEquals(template, TranslationFormat.format(template, ARGS));
        }
    }
}
