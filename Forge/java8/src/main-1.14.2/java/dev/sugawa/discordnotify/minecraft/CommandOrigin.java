package dev.sugawa.discordnotify.minecraft;

import net.minecraft.command.CommandSource;
import net.minecraft.entity.player.ServerPlayerEntity;

/** Finds out who typed a command. The execute command changes the source, but not who typed it. */
final class CommandOrigin {
    private static final int CONSOLE_LEVEL = 4;

    private CommandOrigin() {}

    /** Did a person type it? False for command blocks, signs and functions, even if they execute as a player. */
    static boolean isEnteredByUser(CommandSource source) {
        return !isSilent(source) && (source.hasPermissionLevel(CONSOLE_LEVEL) || isSentByPlayer(source));
    }

    /** Are the replies suppressed, as in functions? Then withFeedbackDisabled returns the source itself. */
    static boolean isSilent(CommandSource source) {
        return source.withFeedbackDisabled() == source;
    }

    /** The receiver of the replies stays the player who typed it. */
    private static boolean isSentByPlayer(CommandSource source) {
        return source.field_197041_c instanceof ServerPlayerEntity;
    }
}
