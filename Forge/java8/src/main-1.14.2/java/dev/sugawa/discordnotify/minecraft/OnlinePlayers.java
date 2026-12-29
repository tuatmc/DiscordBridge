package dev.sugawa.discordnotify.minecraft;

import java.util.List;
import java.util.UUID;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.INetHandler;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.ServerPlayNetHandler;
import net.minecraft.server.MinecraftServer;

/** Finds online players. */
final class OnlinePlayers {
    private OnlinePlayers() {}

    /** The player with this UUID who is online or joining. Null if there is none. */
    static ServerPlayerEntity find(MinecraftServer server, UUID uuid) {
        ServerPlayerEntity listed = server.getPlayerList().getPlayerByUUID(uuid);
        return listed != null ? listed : findConnected(server.getNetworkSystem().field_151272_f, uuid);
    }

    /** A joining player is not in the PlayerList yet. Other threads add connections, so this locks the list. */
    private static ServerPlayerEntity findConnected(List<NetworkManager> connections, UUID uuid) {
        synchronized (connections) {
            for (NetworkManager connection : connections) {
                ServerPlayerEntity player = playerOf(connection);
                if (player != null && player.getUniqueID().equals(uuid)) {
                    return player;
                }
            }
            return null;
        }
    }

    /** Null if the connection is closed, or not that of a player yet. */
    private static ServerPlayerEntity playerOf(NetworkManager connection) {
        INetHandler handler = connection.isChannelOpen() ? connection.getNetHandler() : null;
        return handler instanceof ServerPlayNetHandler ? ((ServerPlayNetHandler) handler).field_147369_b : null;
    }
}
