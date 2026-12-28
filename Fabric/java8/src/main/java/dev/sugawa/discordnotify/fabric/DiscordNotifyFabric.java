package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** The entry point for Fabric. */
public final class DiscordNotifyFabric implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        FabricLoader loader = FabricLoader.getInstance();
        FabricEvents.register(new MinecraftBridge(
                loader.getGameDir(),
                new TomlConfigProvider(loader.getConfigDir()),
                new FabricModTranslations(loader.getAllMods())));
    }
}
