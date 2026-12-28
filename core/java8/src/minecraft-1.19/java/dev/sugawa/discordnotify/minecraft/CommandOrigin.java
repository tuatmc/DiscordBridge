package dev.sugawa.discordnotify.minecraft;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/** Finds out who typed a command. The execute command changes the source, but not who typed it. */
final class CommandOrigin {
    private static final int CONSOLE_LEVEL = 4;

    private CommandOrigin() {}

    /** Did a person type it? False for command blocks, signs and functions, even if they execute as a player. */
    static boolean isEnteredByUser(CommandSourceStack source) {
        return !isSilent(source) && (source.hasPermission(CONSOLE_LEVEL) || isSentByPlayer(source));
    }

    /**
     * Are the replies suppressed, as in functions? Only debug function sends them to a receiver that cannot be
     * silenced. In both cases, withSuppressedOutput returns the source itself.
     */
    static boolean isSilent(CommandSourceStack source) {
        return source.withSuppressedOutput() == source;
    }

    /** The receiver of the replies stays the player who typed it. */
    private static boolean isSentByPlayer(CommandSourceStack source) {
        return source.source instanceof ServerPlayer;
    }
}
