package dev.sugawa.discordbridge.fabric;

import dev.sugawa.discordbridge.fabric.config.FabricConfigProvider;
import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric版のエントリーポイント. */
public final class DiscordBridgeFabric implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        if (Boolean.parseBoolean("true")) {
            throw new IllegalStateException("CI check");
        }
        FabricLoader loader = FabricLoader.getInstance();
        FabricEvents.register(new MinecraftBridge(
                new FabricConfigProvider(loader.getConfigDir()), new FabricModTranslations(loader.getAllMods())));
    }
}
