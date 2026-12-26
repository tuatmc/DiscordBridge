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
    void parsesLegacyUtf8WithoutPropertiesEscapes() throws IOException {
        String legacy = "# comment\r\ninvalid line\r\n"
                + "item.name=日本語=値\r\n"
                + "format=%1$d %2$.1f\r\n"
                + "literal=\\u65e5\\n\\\r\n"
                + "empty=\r\n"
                + "space= value \r\n"
                + "duplicate=old\r\nduplicate=new\r\n";
        assertEquals(
                Map.of(
                        "item.name",
                        "日本語=値",
                        "format",
                        "%1$s %2$s",
                        "literal",
                        "\\u65e5\\n\\",
                        "empty",
                        "",
                        "space",
                        " value ",
                        "duplicate",
                        "new"),
                LanguageFiles.parse(bytes(legacy), LanguageFormat.LEGACY_LANG));
    }

    @Test
    void selectsLegacyAssetNameExplicitly() {
        assertEquals("ja_JP.lang", LanguageFormat.LEGACY_LANG.resourceName("ja_jp"));
        assertEquals("en_US.lang", LanguageFormat.LEGACY_LANG.resourceName("en_us"));
        assertEquals("ja_jp.json", LanguageFormat.JSON.resourceName("ja_jp"));
    }

    @Test
    void ignoresInitialLegacyBomAndEmptyKeys() throws IOException {
        assertEquals(
                Map.of("first", "先頭"),
                LanguageFiles.parse(bytes("\uFEFFfirst=先頭\n=empty key\n"), LanguageFormat.LEGACY_LANG));
        assertEquals(
                Map.of("next", "次"),
                LanguageFiles.parse(bytes("\uFEFF# comment\nnext=次\n"), LanguageFormat.LEGACY_LANG));
    }

    @Test
    void readsLegacyCaseVariantsInJarWithoutReadingJson(@TempDir Path directory) throws IOException {
        URI jar = URI.create("jar:" + directory.resolve("legacy.jar").toUri());
        try (FileSystem files = FileSystems.newFileSystem(jar, Map.of("create", "true"))) {
            Path root = files.getPath("/");
            Path first = Files.createDirectories(root.resolve("assets/first/lang"));
            Path second = Files.createDirectories(root.resolve("assets/second/lang"));
            Files.writeString(first.resolve("ja_JP.lang"), "one=一\nshared=first");
            Files.writeString(second.resolve("ja_jp.lang"), "two=二\nshared=second");
            Files.writeString(second.resolve("en_US.lang"), "english=English");
            Files.writeString(second.resolve("ja_jp.json"), "{\"json\":\"現代\"}");
            assertEquals(
                    Map.of("one", "一", "two", "二", "shared", "second"),
                    LanguageFiles.readAssets(root, "ja_jp", LanguageFormat.LEGACY_LANG));
            assertEquals(Map.of("json", "現代"), LanguageFiles.readAssets(root, "ja_jp"));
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
        return LanguageFiles.parse(bytes(json));
    }

    private static ByteArrayInputStream bytes(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private static void write(Path root, String namespace, String languageCode, String json) throws IOException {
        Path directory = Files.createDirectories(root.resolve("assets/" + namespace + "/lang"));
        Files.writeString(directory.resolve(languageCode + ".json"), json);
    }
}
