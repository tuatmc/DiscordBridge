package dev.sugawa.discordnotify.forge;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import dev.sugawa.discordnotify.config.toml.TomlConfigProvider;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import java.nio.file.Path;
import java.util.Optional;

/** The entry point for Forge. */
@Mod(
        modid = "discordnotify",
        name = "DiscordNotify",
        version = Declaration.VERSION,
        acceptedMinecraftVersions = Declaration.MINECRAFT_RANGE,
        dependencies = "required-after:Forge@" + Declaration.FORGE_RANGE,
        acceptableRemoteVersions = "*")
public final class DiscordNotifyForge {
    /** Empty on a client. */
    private Optional<MinecraftBridge> bridge = Optional.empty();

    /** Runs only on a dedicated server. */
    @Mod.EventHandler
    public void prepare(FMLPreInitializationEvent event) {
        if (event.getSide().isServer()) {
            bridge = Optional.of(createBridge(event.getModConfigurationDirectory()
                    .toPath()
                    .toAbsolutePath()
                    .normalize()));
            bridge.ifPresent(ForgeEvents::register);
        }
    }

    private static MinecraftBridge createBridge(Path configDirectory) {
        return new MinecraftBridge(
                configDirectory.getParent(), new TomlConfigProvider(configDirectory), new ForgeModTranslations());
    }

    /** The server is starting. */
    @Mod.EventHandler
    public void onStarting(FMLServerStartingEvent event) {
        bridge.ifPresent(present -> {
            present.onServerStarting(event.getServer());
            present.registerCommands(event::registerServerCommand);
        });
    }

    /** The server has started. */
    @Mod.EventHandler
    public void onStarted(FMLServerStartedEvent event) {
        bridge.ifPresent(MinecraftBridge::onServerStarted);
    }

    /** The server is stopping. */
    @Mod.EventHandler
    public void onStopping(FMLServerStoppingEvent event) {
        bridge.ifPresent(MinecraftBridge::onServerStopping);
    }

    /** After a crash there is no FMLServerStoppingEvent. */
    @Mod.EventHandler
    public void onStopped(FMLServerStoppedEvent event) {
        bridge.ifPresent(MinecraftBridge::onServerStopping);
    }
}
