package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;

/** The entry point for Forge. */
@Mod("discordnotify")
public final class DiscordNotifyForge {
    /** Runs only on a dedicated server. */
    public DiscordNotifyForge() {
        acceptPlayersWithoutMod();
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            MinecraftForge.EVENT_BUS.register(new ForgeEvents(new MinecraftBridge(
                    FMLPaths.GAMEDIR.get(),
                    new TomlConfigProvider(FMLPaths.CONFIGDIR.get()),
                    new ForgeModTranslations())));
        }
    }

    /** Otherwise the list of servers shows a red cross. Forge for this Minecraft does not read it from mods.toml. */
    private static void acceptPlayersWithoutMod() {
        ModLoadingContext.get()
                .registerExtensionPoint(
                        ExtensionPoint.DISPLAYTEST,
                        () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (version, isServer) -> true));
    }
}
