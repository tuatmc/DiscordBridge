package dev.sugawa.discordnotify.minecraft;

import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;

/** Messages that no player wrote. */
final class SystemMessages {
    private SystemMessages() {}

    /** Shows a message to all players and in the log. */
    static void broadcast(PlayerList players, Component message) {
        players.broadcastMessage(message, ChatType.SYSTEM, Util.NIL_UUID);
    }
}
