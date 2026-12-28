package dev.sugawa.discordnotify.minecraft.version;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/** Finds out who gets the replies of a command. */
public final class CommandReplies {
    private CommandReplies() {}

    /** Do the replies go to the player? The method withSource returns the same object if nothing changes. */
    public static boolean goTo(CommandSourceStack source, ServerPlayer player) {
        return source.withSource(player.commandSource()) == source;
    }
}
