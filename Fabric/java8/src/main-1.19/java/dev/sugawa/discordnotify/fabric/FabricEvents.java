package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

/** Passes the events to the MinecraftBridge. */
final class FabricEvents {
    private FabricEvents() {}

    /** Registers all events. */
    static void register(MinecraftBridge bridge) {
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registries, environment) -> bridge.registerCommands(dispatcher));
        registerServerEvents(bridge);
        registerPlayerEvents(bridge);
    }

    private static void registerServerEvents(MinecraftBridge bridge) {
        ServerLifecycleEvents.SERVER_STARTING.register(bridge::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> bridge.onServerStarted());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> bridge.onServerStopping());
    }

    private static void registerPlayerEvents(MinecraftBridge bridge) {
        PlayerEvents.JOIN.register(bridge::onPlayerJoin);
        PlayerEvents.LEAVE.register(bridge::onPlayerLeave);
        PlayerEvents.DEATH.register(bridge::onDeath);
        PlayerAction.CHAT.listen(bridge::onChat);
        PlayerAction.ADVANCEMENT.listen(bridge::onAdvancement);
    }
}
