package dev.sugawa.discordnotify.language;

import static dev.sugawa.discordnotify.testing.TestValues.map;
import static dev.sugawa.discordnotify.testing.TestValues.write;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModLangFilesTest {
    @TempDir
    Path directory;

    @Test
    void readsJarsAndDirectoriesAndSkipsBrokenJars() throws IOException {
        Path classes = Files.createDirectories(directory.resolve("classes/assets/a/lang"));
        write(classes.resolve("ja_JP.lang"), "a=1");
        write(directory.resolve("broken.jar"), "no jar");
        assertEquals(
                map("a", "1", "b", "2"),
                ModLangFiles.read(
                        Arrays.asList(file("classes"), file("broken.jar"), jar("assets/b/lang/ja_jp.lang", "b=2")),
                        "ja_jp"));
    }

    private File file(String name) {
        return directory.resolve(name).toFile();
    }

    private File jar(String name, String content) throws IOException {
        Path jar = directory.resolve("mod.jar");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new ZipEntry(name));
            zip.write(content.getBytes(StandardCharsets.UTF_8));
        }
        return jar.toFile();
    }
}
