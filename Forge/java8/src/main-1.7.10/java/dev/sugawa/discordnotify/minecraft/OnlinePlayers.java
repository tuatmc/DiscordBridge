package dev.sugawa.discordnotify.minecraft;

import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

/** The players of the server. */
final class OnlinePlayers {
    private final MinecraftServer server;

    /** Takes the server. */
    OnlinePlayers(MinecraftServer server) {
        this.server = server;
    }

    /** Is it a player who is online? False for fake players of mods. */
    boolean isOnline(ICommandSender sender) {
        return server.getConfigurationManager().playerEntityList.contains(sender);
    }
}
