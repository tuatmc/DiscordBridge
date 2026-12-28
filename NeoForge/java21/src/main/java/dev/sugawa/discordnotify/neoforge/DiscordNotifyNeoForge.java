package dev.sugawa.discordnotify.neoforge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import dev.sugawa.discordnotify.neoforge.config.NeoForgeConfigProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/** The entry point for NeoForge. */
@Mod("discordnotify")
public final class DiscordNotifyNeoForge {
    /** Does nothing on a client. */
    public DiscordNotifyNeoForge(Dist side, ModContainer container) {
        if (side == Dist.DEDICATED_SERVER) {
            NeoForgeEvents.register(new MinecraftBridge(
                    FMLPaths.GAMEDIR.get(),
                    new NeoForgeConfigProvider(FMLPaths.CONFIGDIR.get(), container),
                    new NeoForgeModTranslations()));
        }
    }
}
