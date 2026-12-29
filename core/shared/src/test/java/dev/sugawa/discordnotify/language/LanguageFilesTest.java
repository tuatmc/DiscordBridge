package dev.sugawa.discordnotify.language;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static dev.sugawa.discordnotify.testing.TestValues.write;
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
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LanguageFilesTest {
    @Test
    void parsesOnlyTexts() throws IOException {
        assertEquals(
                map("a", "石 %s", "b", "%1$s %2$s"),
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
        try (FileSystem files = FileSystems.newFileSystem(jar, map("create", "true"))) {
            Path root = files.getPath("/");
            assertEquals(Collections.emptyMap(), LanguageFiles.readAssets(root, new JsonFormat(), "ja_jp"));
            addFile(root, "one", "ja_jp", "{\"one\": \"1\"}");
            addFile(root, "broken", "ja_jp", "{");
            addFile(root, "two", "ja_jp", "{\"two\": \"2\"}");
            addFile(root, "two", "en_us", "{\"three\": \"3\"}");
            assertEquals(map("one", "1", "two", "2"), LanguageFiles.readAssets(root, new JsonFormat(), "ja_jp"));
        }
    }

    private static Map<String, String> parse(String json) throws IOException {
        return new JsonFormat().parse(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)));
    }

    private static void addFile(Path root, String namespace, String languageCode, String json) throws IOException {
        Path directory = Files.createDirectories(root.resolve("assets/" + namespace + "/lang"));
        write(directory.resolve(languageCode + ".json"), json);
    }
}
