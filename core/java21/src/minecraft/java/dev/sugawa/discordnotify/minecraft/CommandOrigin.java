package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.minecraft.version.CommandReplies;
import dev.sugawa.discordnotify.minecraft.version.PermissionLevels;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;

/** Finds out who typed a command. The execute command changes the source, but not who typed it. */
final class CommandOrigin {
    private static final int CONSOLE_LEVEL = 4;

    private CommandOrigin() {}

    /** Did a person type it? False for command blocks, signs and functions, even if they execute as a player. */
    static boolean isEnteredByUser(CommandSourceStack source) {
        return !isInFunction(source) && (PermissionLevels.has(source, CONSOLE_LEVEL) || isSentByPlayer(source));
    }

    /**
     * Functions run without replies. Only debug function sends them to a receiver that cannot be silenced.
     * In both cases, withSuppressedOutput returns the source itself.
     */
    private static boolean isInFunction(CommandSourceStack source) {
        return source.withSuppressedOutput() == source;
    }

    /**
     * On a join and a respawn, the commands are sent before the player is in the list, so this also looks at the
     * player of the source.
     */
    private static boolean isSentByPlayer(CommandSourceStack source) {
        return Stream.concat(
                        Stream.ofNullable(source.getPlayer()), source.getServer().getPlayerList().getPlayers().stream())
                .anyMatch(player -> CommandReplies.goTo(source, player));
    }
}
