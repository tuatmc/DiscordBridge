package dev.sugawa.discordbridge.forge.version;

import java.util.List;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.locating.IModFile;

/** 読み込まれたModのファイル. */
public final class LoadedModFiles {
    private LoadedModFiles() {}

    /** 全てのModのファイル. */
    public static List<IModFile> list() {
        return ModList.get().getModFiles().stream().map(IModFileInfo::getFile).toList();
    }
}
