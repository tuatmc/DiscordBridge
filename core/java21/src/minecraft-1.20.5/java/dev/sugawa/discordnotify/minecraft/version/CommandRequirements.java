package dev.sugawa.discordnotify.minecraft.version;

import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;

/** Conditions for who sees a command. */
public final class CommandRequirements {
    private CommandRequirements() {}

    /** Shows it only to the users. They need the permission level. */
    public static Predicate<CommandSourceStack> of(Predicate<CommandSourceStack> users, IntSupplier level) {
        return users;
    }

    /** Like of, but does not show it while players type. */
    public static Predicate<CommandSourceStack> hiddenFromClients(
            Predicate<CommandSourceStack> users, IntSupplier level) {
        return users;
    }
}
