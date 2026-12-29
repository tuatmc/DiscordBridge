package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import dev.sugawa.discordnotify.minecraft.PlayerAction;

/** Passes the events to the MinecraftBridge. */
final class FabricEvents {
    private FabricEvents() {}

    /** Registers all events. */
    static void register(MinecraftBridge bridge) {
        ServerEvents.register(bridge);
        PlayerEvents.JOIN.register(bridge::onPlayerJoin);
        PlayerEvents.LEAVE.register(bridge::onPlayerLeave);
        PlayerEvents.DEATH.register(bridge::onDeath);
        PlayerAction.CHAT.listen(bridge::onChat);
        PlayerAction.ADVANCEMENT.listen(bridge::onAdvancement);
    }
}
