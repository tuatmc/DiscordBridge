package dev.sugawa.discordnotify.neoforge.version;

import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import net.neoforged.neoforgespi.locating.IModFile;

/** Language files in the file of a mod. */
public final class ModLanguageFiles {
    private ModLanguageFiles() {}

    /** Merges assets/(any)/lang/(languageCode).json. Logs and skips broken files. */
    public static Map<String, String> read(IModFile file, String languageCode) {
        Path path = file.getFilePath();
        try {
            return Files.isDirectory(path) ? readDirectory(path, languageCode) : readJar(path, languageCode);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> readJar(Path path, String languageCode) throws IOException {
        try (FileSystem jar = FileSystems.newFileSystem(path)) {
            return readDirectory(jar.getPath("/"), languageCode);
        }
    }

    private static Map<String, String> readDirectory(Path root, String languageCode) throws IOException {
        return LanguageFiles.readAssets(root, new JsonFormat(), languageCode);
    }
}
