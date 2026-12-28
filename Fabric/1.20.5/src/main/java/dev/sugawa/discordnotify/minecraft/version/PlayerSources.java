package dev.sugawa.discordnotify.minecraft.version;

import dev.sugawa.discordnotify.mixin.ServerGamePacketListenerInvoker;
import net.minecraft.commands.CommandSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** Finds the receiver of the replies to the commands of a player. */
final class PlayerSources {
    private PlayerSources() {}

    /**
     * Takes it from a parsed command. ServerPlayer is no CommandSource from 1.21.2, and the method that creates the
     * source of a player has another intermediary name there. Null for players of other mods without a connection.
     */
    static CommandSource of(ServerPlayer player) {
        return player.connection == null ? null : parseAs(player, player.connection);
    }

    /** During a respawn, the connection still has the old player when the game sends the commands to the new one. */
    private static CommandSource parseAs(ServerPlayer player, ServerGamePacketListenerImpl connection) {
        ServerPlayer current = connection.player;
        connection.player = player;
        try {
            ServerGamePacketListenerInvoker listener = (ServerGamePacketListenerInvoker) connection;
            return listener.discordnotify$parseCommand("").getContext().getSource().source;
        } finally {
            connection.player = current;
        }
    }
}
