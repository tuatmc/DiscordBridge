package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.fabric.config.FabricConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric版のエントリーポイント. */
public final class DiscordNotifyFabric implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        FabricLoader loader = FabricLoader.getInstance();
        FabricEvents.register(new MinecraftBridge(
                new FabricConfigProvider(loader.getConfigDir()), new FabricModTranslations(loader.getAllMods())));
    }
}
