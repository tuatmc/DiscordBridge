package dev.sugawa.discordnotify.minecraft;

import java.util.UUID;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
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

    /** The online player with this UUID. Null if there is none. */
    EntityPlayerMP find(UUID uuid) {
        for (Object player : server.getConfigurationManager().playerEntityList) {
            if (((EntityPlayerMP) player).getUniqueID().equals(uuid)) {
                return (EntityPlayerMP) player;
            }
        }
        return null;
    }
}
