package dev.sugawa.discordbridge.minecraft;

import java.util.List;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** 参加しているプレイヤーの検索. */
final class OnlinePlayers {
    private OnlinePlayers() {}

    /** 同じUUIDで参加しているか, 参加の途中のプレイヤー. いなければ null. */
    static ServerPlayer find(MinecraftServer server, UUID uuid) {
        ServerPlayer listed = server.getPlayerList().getPlayer(uuid);
        return listed != null ? listed : findConnected(server.getConnection().getConnections(), uuid);
    }

    /** 参加の途中では PlayerList にまだいない. 接続はほかのスレッドからも増えるので, 一覧をロックして回す. */
    private static ServerPlayer findConnected(List<Connection> connections, UUID uuid) {
        synchronized (connections) {
            for (Connection connection : connections) {
                if (connection.isConnected()
                        && connection.getPacketListener() instanceof ServerGamePacketListenerImpl listener
                        && listener.player.getUUID().equals(uuid)) {
                    return listener.player;
                }
            }
            return null;
        }
    }
}
