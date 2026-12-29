package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The entry point for Forge. */
@Mod("discordnotify")
public final class DiscordNotifyForge {
    /** Runs only on a dedicated server. */
    public DiscordNotifyForge() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            ForgeEvents.register(new MinecraftBridge(
                    FMLPaths.GAMEDIR.get(),
                    new TomlConfigProvider(FMLPaths.CONFIGDIR.get()),
                    new ForgeModTranslations()));
        }
    }
}
