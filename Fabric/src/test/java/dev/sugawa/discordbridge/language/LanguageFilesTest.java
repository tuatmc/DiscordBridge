package dev.sugawa.discordbridge.language;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LanguageFilesTest {
    @Test
    void parsesOnlyTexts() throws IOException {
        assertEquals(
                Map.of("a", "石 %s", "b", "%1$s %2$s"),
                parse("{\"a\": \"石 %s\", \"b\": \"%1$d %2$.1f\", \"c\": [{\"text\": \"x\"}], \"d\": null}"));
    }

    @Test
    void rejectsBrokenFiles() {
        for (String json : new String[] {"", "[]", "{\"a\": ", "{\"a\" \"b\"}"}) {
            assertThrows(IOException.class, () -> parse(json), json);
        }
    }

    @Test
    void mergesAllNamespacesInJar(@TempDir Path directory) throws IOException {
        URI jar = URI.create("jar:" + directory.resolve("mod.jar").toUri());
        try (FileSystem files = FileSystems.newFileSystem(jar, Map.of("create", "true"))) {
            Path root = files.getPath("/");
            assertEquals(Map.of(), LanguageFiles.readAssets(root, "ja_jp"));
            write(root, "one", "ja_jp", "{\"one\": \"1\"}");
            write(root, "broken", "ja_jp", "{");
            write(root, "two", "ja_jp", "{\"two\": \"2\"}");
            write(root, "two", "en_us", "{\"three\": \"3\"}");
            assertEquals(Map.of("one", "1", "two", "2"), LanguageFiles.readAssets(root, "ja_jp"));
        }
    }

    private static Map<String, String> parse(String json) throws IOException {
        return LanguageFiles.parse(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    private static void write(Path root, String namespace, String languageCode, String json) throws IOException {
        Path directory = Files.createDirectories(root.resolve("assets/" + namespace + "/lang"));
        Files.writeString(directory.resolve(languageCode + ".json"), json);
    }
}
