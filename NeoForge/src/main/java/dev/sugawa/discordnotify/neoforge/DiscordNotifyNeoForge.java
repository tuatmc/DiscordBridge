package dev.sugawa.discordnotify.neoforge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import dev.sugawa.discordnotify.neoforge.config.NeoForgeConfigProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

/** NeoForge版のエントリーポイント. 専用サーバーでだけ読み込まれる. */
@Mod(value = "discordnotify", dist = Dist.DEDICATED_SERVER)
public final class DiscordNotifyNeoForge {
    /** Configとイベントを登録する. */
    public DiscordNotifyNeoForge(ModContainer container) {
        NeoForgeConfigProvider config = new NeoForgeConfigProvider(FMLPaths.CONFIGDIR.get(), container);
        NeoForgeEvents.register(new MinecraftBridge(config, new NeoForgeModTranslations()));
    }
}
