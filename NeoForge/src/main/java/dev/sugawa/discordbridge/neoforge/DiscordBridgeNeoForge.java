package dev.sugawa.discordbridge.neoforge;

import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import dev.sugawa.discordbridge.neoforge.config.NeoForgeConfigProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/** NeoForge版のエントリーポイント. 専用サーバーでだけ読み込まれる. */
@Mod(value = "discordbridge", dist = Dist.DEDICATED_SERVER)
public final class DiscordBridgeNeoForge {
    /** Configとイベントを登録する. */
    public DiscordBridgeNeoForge(ModContainer container) {
        NeoForgeConfigProvider config = new NeoForgeConfigProvider(FMLPaths.CONFIGDIR.get(), container);
        NeoForgeEvents.register(new MinecraftBridge(config, new NeoForgeModTranslations()));
    }
}
