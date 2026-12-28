package dev.sugawa.discordnotify.minecraft.version;

import net.minecraft.commands.CommandSource;
import net.minecraft.server.level.ServerPlayer;

/** Finds the receiver of the replies to the commands of a player. */
final class PlayerSources {
    private PlayerSources() {}

    /** Takes it from the source of a command, because ServerPlayer is no CommandSource from 1.21.2. */
    static CommandSource of(ServerPlayer player) {
        return player.createCommandSourceStack().source;
    }
}
