package dev.sugawa.discordnotify.minecraft.version;

import dev.sugawa.discordnotify.mixin.ServerGamePacketListenerInvoker;
import net.minecraft.commands.CommandSource;
import net.minecraft.server.level.ServerPlayer;

/** Finds the receiver of the replies to the commands of a player. */
final class PlayerSources {
    private PlayerSources() {}

    /**
     * Takes it from a parsed command. ServerPlayer is no CommandSource from 1.21.2, and the method that creates the
     * source of a player has another intermediary name there.
     */
    static CommandSource of(ServerPlayer player) {
        ServerGamePacketListenerInvoker listener = (ServerGamePacketListenerInvoker) player.connection;
        return listener.discordnotify$parseCommand("").getContext().getSource().source;
    }
}
