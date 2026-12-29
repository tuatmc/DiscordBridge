package dev.sugawa.discordnotify.minecraft;

import java.util.List;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** Finds online players. */
final class OnlinePlayers {
    private OnlinePlayers() {}

    /** The player with this UUID who is online or joining. Null if there is none. */
    static ServerPlayer find(MinecraftServer server, UUID uuid) {
        ServerPlayer listed = server.getPlayerList().getPlayer(uuid);
        return listed != null ? listed : findConnected(server.getConnection().connections, uuid);
    }

    /** A joining player is not in the PlayerList yet. Other threads add connections, so this locks the list. */
    private static ServerPlayer findConnected(List<Connection> connections, UUID uuid) {
        synchronized (connections) {
            for (Connection connection : connections) {
                ServerPlayer player = playerOf(connection);
                if (player != null && player.getUUID().equals(uuid)) {
                    return player;
                }
            }
            return null;
        }
    }

    private static ServerPlayer playerOf(Connection connection) {
        PacketListener listener = connection.getPacketListener();
        return connection.isConnected() && listener instanceof ServerGamePacketListenerImpl
                ? ((ServerGamePacketListenerImpl) listener).player
                : null;
    }
}
