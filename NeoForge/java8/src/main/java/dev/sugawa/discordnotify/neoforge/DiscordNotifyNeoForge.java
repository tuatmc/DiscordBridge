package dev.sugawa.discordnotify.neoforge;

import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

/** The entry point for NeoForge. */
@Mod("discordnotify")
public final class DiscordNotifyNeoForge {
    /** Runs only on a dedicated server. */
    public DiscordNotifyNeoForge() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            NeoForgeEvents.register(new MinecraftBridge(
                    FMLPaths.GAMEDIR.get(),
                    new TomlConfigProvider(FMLPaths.CONFIGDIR.get()),
                    new NeoForgeModTranslations()));
        }
    }
}
