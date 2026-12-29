package dev.sugawa.discordnotify.minecraft;

import java.util.List;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;

/** Finds online players. */
final class OnlinePlayers {
    private OnlinePlayers() {}

    /** The player with this UUID who is online or joining. Null if there is none. */
    static EntityPlayerMP find(MinecraftServer server, UUID uuid) {
        EntityPlayerMP listed = server.getPlayerList().getPlayerByUUID(uuid);
        return listed != null ? listed : findConnected(server.getNetworkSystem().networkManagers, uuid);
    }

    /** A joining player is not in the PlayerList yet. Other threads add connections, so this locks the list. */
    private static EntityPlayerMP findConnected(List<NetworkManager> connections, UUID uuid) {
        synchronized (connections) {
            for (NetworkManager connection : connections) {
                EntityPlayerMP player = playerOf(connection);
                if (player != null && player.getUniqueID().equals(uuid)) {
                    return player;
                }
            }
            return null;
        }
    }

    /** Null if the connection is closed, or not that of a player yet. */
    private static EntityPlayerMP playerOf(NetworkManager connection) {
        INetHandler handler = connection.isChannelOpen() ? connection.getNetHandler() : null;
        return handler instanceof NetHandlerPlayServer ? ((NetHandlerPlayServer) handler).player : null;
    }
}
