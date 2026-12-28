package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

/** Events of the server from Fabric API. */
final class ServerEvents {
    private ServerEvents() {}

    /** Registers the events of the server and the commands. */
    static void register(MinecraftBridge bridge) {
        CommandRegistrationCallback.EVENT.register((dispatcher, dedicated) -> bridge.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> start(bridge, server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> bridge.onServerStopping());
    }

    /** The oldest Fabric API has no event before the start. */
    private static void start(MinecraftBridge bridge, MinecraftServer server) {
        bridge.onServerStarting(server);
        bridge.onServerStarted();
    }
}
