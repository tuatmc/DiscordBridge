package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.language.ModLangFiles;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.io.File;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

/** Translations in the mods that Forge loaded. */
final class ForgeModTranslations implements ModTranslations {
    @Override
    public Map<String, String> load(String languageCode) {
        return ModLangFiles.read(modFiles(), languageCode);
    }

    /** Mods can share a file, and the containers of Minecraft and of coremods have none that exists. */
    private static Set<File> modFiles() {
        return Loader.instance().getActiveModList().stream()
                .map(ModContainer::getSource)
                .filter(file -> file != null && file.exists())
                .collect(Collectors.toSet());
    }
}
