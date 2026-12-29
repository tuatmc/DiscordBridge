package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;

/** Forge for Minecraft 1.12 and 1.12.1 has no event for advancements, so they are not sent. */
final class AdvancementEvents {
    private AdvancementEvents() {}

    /** Registers nothing. */
    static void register(MinecraftBridge bridge) {}
}
