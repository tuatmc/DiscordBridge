package dev.sugawa.discordnotify.minecraft.version;

import com.mojang.serialization.MapCodec;
import java.util.NoSuchElementException;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

/** Conditions for who sees a command. Parsing does not know the source, so only the level counts until it runs. */
public final class CommandRequirements {
    private CommandRequirements() {}

    /** Shows it only to the users. They need the permission level. */
    public static Predicate<CommandSourceStack> of(Predicate<CommandSourceStack> users, IntSupplier level) {
        return Commands.hasPermission(new Check(permissions -> hasLevel(permissions, level)));
    }

    /** Like of, but does not show it while players type. */
    public static Predicate<CommandSourceStack> hiddenFromClients(
            Predicate<CommandSourceStack> users, IntSupplier level) {
        return Commands.hasPermission(
                new Check(permissions -> hasLevel(permissions, level) && isParsingForExecution()));
    }

    private static boolean hasLevel(PermissionSet permissions, IntSupplier level) {
        return permissions.hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level.getAsInt())));
    }

    private static boolean isParsingForExecution() {
        try {
            return !(CommandBox.grabParseContext() instanceof SuggestionContext);
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private record Check(Predicate<PermissionSet> condition) implements PermissionCheck {
        @Override
        public boolean check(PermissionSet permissions) {
            return condition.test(permissions);
        }

        @Override
        public MapCodec<Check> codec() {
            return MapCodec.unit(this);
        }
    }
}
