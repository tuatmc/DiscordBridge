package dev.sugawa.discordnotify.neoforge.version;

import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import net.neoforged.neoforgespi.locating.IModFile;

/** Language files in the file of a mod. */
public final class ModLanguageFiles {
    private ModLanguageFiles() {}

    /** Merges assets/(any)/lang/(languageCode).json. Logs and skips broken files. */
    public static Map<String, String> read(IModFile file, String languageCode) {
        try {
            return LanguageFiles.readAssets(file.findResource("/"), new JsonFormat(), languageCode);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
