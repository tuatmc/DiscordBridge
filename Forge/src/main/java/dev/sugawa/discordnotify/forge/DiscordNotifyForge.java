package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.forge.config.ForgeConfigProvider;
import dev.sugawa.discordnotify.forge.version.ForgeEvents;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge版のエントリーポイント. */
@Mod("discordnotify")
public final class DiscordNotifyForge {
    /** 専用サーバーでだけ動かす. */
    public DiscordNotifyForge() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            ForgeConfigProvider config = new ForgeConfigProvider(FMLPaths.CONFIGDIR.get());
            ForgeEvents.register(new MinecraftBridge(config, new ForgeModTranslations()));
        }
    }
}
