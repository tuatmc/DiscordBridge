package dev.sugawa.discordbridge.forge;

import dev.sugawa.discordbridge.forge.config.ForgeConfigProvider;
import dev.sugawa.discordbridge.forge.version.ForgeEvents;
import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** Forge版のエントリーポイント. */
@Mod("discordbridge")
public final class DiscordBridgeForge {
    /** 専用サーバーでだけ動かす. */
    public DiscordBridgeForge() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            ForgeConfigProvider config = new ForgeConfigProvider(FMLPaths.CONFIGDIR.get());
            ForgeEvents.register(new MinecraftBridge(config, new ForgeModTranslations()));
        }
    }
}
