package dev.sugawa.discordnotify.minecraft;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import dev.sugawa.discordnotify.command.CommandResult;
import java.util.Collections;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.command.CommandSource;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Runs commands after a permission check, and shows the result only to the source. */
final class CommandRunner {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final CommandResult DENIED = failure("You do not have permission to use this command here.");
    private static final CommandResult CRASHED = failure("The command failed unexpectedly. See the server log.");

    private final Predicate<CommandSource> permission;
    private final Function<CommandSource, Optional<CommandResult>> refusal;

    /** Takes the condition for who may run the commands. */
    CommandRunner(Predicate<CommandSource> permission) {
        this(permission, source -> Optional.empty());
    }

    /** Also takes the result for those who are refused although they meet the condition. */
    CommandRunner(Predicate<CommandSource> permission, Function<CommandSource, Optional<CommandResult>> refusal) {
        this.permission = permission;
        this.refusal = refusal;
    }

    /** May the source run the commands? Those who are refused still see them. */
    boolean allows(CommandSource source) {
        return permission.test(source);
    }

    /**
     * Makes a command for Brigadier. It checks the permission again, because execute and functions change the source
     * after parsing.
     */
    Command<CommandSource> run(Function<CommandContext<CommandSource>, CommandResult> action) {
        return context -> respond(context.getSource(), execute(context, action));
    }

    /** A changed loader API causes a LinkageError. Brigadier does not catch it, and the server would crash. */
    private CommandResult execute(
            CommandContext<CommandSource> context, Function<CommandContext<CommandSource>, CommandResult> action) {
        CommandSource source = context.getSource();
        try {
            return allows(source) ? refusal.apply(source).orElseGet(() -> action.apply(context)) : DENIED;
        } catch (Exception | LinkageError e) {
            LOGGER.error("A discordnotify command failed", withoutMessages(e));
            return CRASHED;
        }
    }

    private static CommandResult failure(String line) {
        return new CommandResult(false, Collections.singletonList(line));
    }

    /** Keeps only the types and the places, because the messages of exceptions can contain the token. */
    private static Throwable withoutMessages(Throwable error) {
        Throwable cause = error.getCause() == null ? null : withoutMessages(error.getCause());
        Throwable safe = new Throwable(error.getClass().getName(), cause);
        safe.setStackTrace(error.getStackTrace());
        return safe;
    }

    /** Sends all lines at once, because RCON joins separate messages without a line break. */
    private static int respond(CommandSource source, CommandResult result) {
        ITextComponent text = new StringTextComponent(String.join("\n", result.lines()));
        if (result.success()) {
            source.sendFeedback(text, false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendErrorMessage(text);
        return 0;
    }
}
