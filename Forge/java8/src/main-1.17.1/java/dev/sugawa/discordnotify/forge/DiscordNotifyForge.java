package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The entry point for Forge. */
@Mod("discordnotify")
public final class DiscordNotifyForge {
    /** The IGNORESERVERONLY of Forge, whose class moves in 1.18. */
    private static final String IGNORE_SERVER_ONLY = "OHNOES" + "\uD83D\uDE31".repeat(17);

    /** Runs only on a dedicated server. */
    public DiscordNotifyForge() {
        acceptPlayersWithoutMod();
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            ForgeEvents.register(new MinecraftBridge(
                    FMLPaths.GAMEDIR.get(),
                    new TomlConfigProvider(FMLPaths.CONFIGDIR.get()),
                    new ForgeModTranslations()));
        }
    }

    /** Otherwise the list of servers shows a red cross. Forge before 40.2.14 does not read it from mods.toml. */
    private static void acceptPlayersWithoutMod() {
        ModLoadingContext.get()
                .registerExtensionPoint(
                        IExtensionPoint.DisplayTest.class,
                        () -> new IExtensionPoint.DisplayTest(() -> IGNORE_SERVER_ONLY, (version, isServer) -> true));
    }
}
