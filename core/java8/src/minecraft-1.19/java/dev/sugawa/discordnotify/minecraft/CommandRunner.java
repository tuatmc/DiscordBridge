package dev.sugawa.discordnotify.minecraft;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import dev.sugawa.discordnotify.command.CommandResult;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Runs commands after a permission check, and shows the result only to the source. */
final class CommandRunner {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final CommandResult DENIED =
            new CommandResult(false, List.of("You do not have permission to use this command here."));
    private static final CommandResult CRASHED =
            new CommandResult(false, List.of("The command failed unexpectedly. See the server log."));

    private final Predicate<CommandSourceStack> permission;
    private final Function<CommandSourceStack, Optional<CommandResult>> refusal;

    /** Takes the condition for who may run the commands. */
    CommandRunner(Predicate<CommandSourceStack> permission) {
        this(permission, source -> Optional.empty());
    }

    /** Also takes the result for those who are refused although they meet the condition. */
    CommandRunner(
            Predicate<CommandSourceStack> permission, Function<CommandSourceStack, Optional<CommandResult>> refusal) {
        this.permission = permission;
        this.refusal = refusal;
    }

    /** May the source run the commands? Those who are refused still see them. */
    boolean allows(CommandSourceStack source) {
        return permission.test(source);
    }

    /**
     * Makes a command for Brigadier. It checks the permission again, because execute and functions change the source
     * after parsing.
     */
    Command<CommandSourceStack> run(Function<CommandContext<CommandSourceStack>, CommandResult> action) {
        return context -> respond(context.getSource(), execute(context, action));
    }

    /** A changed loader API causes a LinkageError. Brigadier does not catch it, and the server would crash. */
    private CommandResult execute(
            CommandContext<CommandSourceStack> context,
            Function<CommandContext<CommandSourceStack>, CommandResult> action) {
        CommandSourceStack source = context.getSource();
        try {
            return allows(source) ? refusal.apply(source).orElseGet(() -> action.apply(context)) : DENIED;
        } catch (Exception | LinkageError e) {
            LOGGER.error("A discordnotify command failed", withoutMessages(e));
            return CRASHED;
        }
    }

    /** Keeps only the types and the places, because the messages of exceptions can contain the token. */
    private static Throwable withoutMessages(Throwable error) {
        Throwable cause = error.getCause() == null ? null : withoutMessages(error.getCause());
        Throwable safe = new Throwable(error.getClass().getName(), cause);
        safe.setStackTrace(error.getStackTrace());
        return safe;
    }

    /** Sends all lines at once, because RCON joins separate messages without a line break. */
    private static int respond(CommandSourceStack source, CommandResult result) {
        Component text = Component.literal(String.join("\n", result.lines()));
        if (result.success()) {
            sendSuccess(source, text);
            return Command.SINGLE_SUCCESS;
        }
        source.sendFailure(text);
        return 0;
    }

    /** What sendSuccess of the source does. Its signature changes in 1.20. */
    private static void sendSuccess(CommandSourceStack source, Component text) {
        if (source.source.acceptsSuccess() && !CommandOrigin.isSilent(source)) {
            source.source.sendSystemMessage(text);
        }
    }
}
