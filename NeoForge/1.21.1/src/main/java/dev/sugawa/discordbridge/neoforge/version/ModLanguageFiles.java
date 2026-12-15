package dev.sugawa.discordbridge.neoforge.version;

import dev.sugawa.discordbridge.language.LanguageFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import net.neoforged.neoforgespi.locating.IModFile;

/** Modのファイルにある言語ファイル. */
public final class ModLanguageFiles {
    private ModLanguageFiles() {}

    /** assets/(任意)/lang/(languageCode).json をまとめて読む. 壊れたファイルは飛ばしてログに出す. */
    public static Map<String, String> read(IModFile file, String languageCode) {
        try {
            return LanguageFiles.readAssets(file.findResource("/"), languageCode);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
