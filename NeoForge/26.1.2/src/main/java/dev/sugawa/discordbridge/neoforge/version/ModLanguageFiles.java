package dev.sugawa.discordbridge.neoforge.version;

import dev.sugawa.discordbridge.language.LanguageFiles;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;
import net.neoforged.fml.jarcontents.JarResource;
import net.neoforged.neoforgespi.locating.IModFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Modのファイルにある言語ファイル. */
public final class ModLanguageFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private ModLanguageFiles() {}

    /** assets/(任意)/lang/(languageCode).json をまとめて読む. 壊れたファイルは飛ばしてログに出す. */
    public static Map<String, String> read(IModFile file, String languageCode) {
        Map<String, String> translations = new HashMap<>();
        find(file, languageCode).forEach((path, resource) -> {
            try (InputStream json = resource.open()) {
                translations.putAll(LanguageFiles.parse(json));
            } catch (IOException e) {
                LOGGER.warn("Skipped a broken language file: {} in {}", path, file.getFileName(), e);
            }
        });
        return translations;
    }

    private static SortedMap<String, JarResource> find(IModFile file, String languageCode) {
        Pattern languageFile = Pattern.compile("assets/[^/]+/lang/" + Pattern.quote(languageCode) + "\\.json");
        SortedMap<String, JarResource> found = new TreeMap<>();
        file.getContents().visitContent("assets", (path, resource) -> {
            if (languageFile.matcher(path).matches()) {
                found.put(path, resource.retain());
            }
        });
        return found;
    }
}
