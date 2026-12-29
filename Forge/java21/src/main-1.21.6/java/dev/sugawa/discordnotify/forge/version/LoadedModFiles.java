package dev.sugawa.discordnotify.forge.version;

import java.util.List;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.locating.IModFile;

/** The files of the loaded mods. */
public final class LoadedModFiles {
    private LoadedModFiles() {}

    /** The files of all mods. */
    public static List<IModFile> list() {
        return ModList.get().getModFiles().stream().map(IModFileInfo::getFile).toList();
    }
}
