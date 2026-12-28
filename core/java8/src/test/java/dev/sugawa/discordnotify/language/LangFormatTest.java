package dev.sugawa.discordnotify.language;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static dev.sugawa.discordnotify.testing.TestValues.write;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LangFormatTest {
    private final LanguageFormat format = new LangFormat();

    @Test
    void triesBothNames() {
        assertEquals(Arrays.asList("ja_JP.lang", "ja_jp.lang"), format.fileNames("ja_jp"));
        assertEquals(Arrays.asList("eo.lang"), format.fileNames("eo"));
    }

    @Test
    void readsLinesLikeVanilla() throws IOException {
        assertEquals(
                map("a.b", "石 %s = %1$s", " c", " \\n ", "d", ""),
                parse("#comment=x\r\n\r\na.b=石 %d = %1$.2f\r\n c= \\n \nno separator\nd="));
    }

    @Test
    void readsPropertiesIfMarked() throws IOException {
        assertEquals(
                map("a", "line\nnext %s", "b", "石"),
                parse("# comment\n#PARSE_ESCAPES\na = line\\nnext %d\nb=\\u77f3\n"));
        assertThrows(IOException.class, () -> parse("#PARSE_ESCAPES\na=\\u12"));
    }

    @Test
    void findsEitherNameInMods(@TempDir Path root) throws IOException {
        write(Files.createDirectories(root.resolve("assets/one/lang")).resolve("ja_JP.lang"), "one=1");
        write(Files.createDirectories(root.resolve("assets/two/lang")).resolve("ja_jp.lang"), "two=2");
        assertEquals(map("one", "1", "two", "2"), LanguageFiles.readAssets(root, format, "ja_jp"));
    }

    private Map<String, String> parse(String file) throws IOException {
        return format.parse(new ByteArrayInputStream(file.getBytes(StandardCharsets.UTF_8)));
    }
}
