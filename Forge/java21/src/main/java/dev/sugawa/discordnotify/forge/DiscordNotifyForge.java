package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.forge.config.ForgeConfigProvider;
import dev.sugawa.discordnotify.forge.version.ForgeEvents;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The entry point for Forge. */
@Mod("discordnotify")
public final class DiscordNotifyForge {
    /** Does nothing on a client. */
    public DiscordNotifyForge() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            ForgeEvents.register(new MinecraftBridge(
                    FMLPaths.GAMEDIR.get(),
                    new ForgeConfigProvider(FMLPaths.CONFIGDIR.get()),
                    new ForgeModTranslations()));
        }
    }
}
