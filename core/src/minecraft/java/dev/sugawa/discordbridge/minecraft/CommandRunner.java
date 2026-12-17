package dev.sugawa.discordbridge.minecraft;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import dev.sugawa.discordbridge.command.CommandResult;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 権限を確かめてコマンドを実行し, 結果を実行者だけに表示する. */
final class CommandRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final CommandResult DENIED =
            new CommandResult(false, List.of("You do not have permission to use this command here."));
    private static final CommandResult CRASHED =
            new CommandResult(false, List.of("The command failed unexpectedly. See the server log."));

    private final Predicate<CommandSourceStack> permission;
    private final Function<CommandSourceStack, Optional<CommandResult>> refusal;

    /** 実行できる人の条件を受け取る. */
    CommandRunner(Predicate<CommandSourceStack> permission) {
        this(permission, source -> Optional.empty());
    }

    /** 実行できる人の条件と, その人にも断るときの結果を受け取る. */
    CommandRunner(
            Predicate<CommandSourceStack> permission, Function<CommandSourceStack, Optional<CommandResult>> refusal) {
        this.permission = permission;
        this.refusal = refusal;
    }

    /** 実行できる人か. 断る結果があってもコマンドは見える. */
    boolean allows(CommandSourceStack source) {
        return permission.test(source);
    }

    /**
     * brigadierに渡す処理を作る.
     * executeやfunctionでは構文解析の後に実行者が変わるので, 実行時にも権限を確かめる.
     */
    Command<CommandSourceStack> run(Function<CommandContext<CommandSourceStack>, CommandResult> action) {
        return context -> respond(context.getSource(), execute(context, action));
    }

    /** ローダーのAPIが変わるとLinkageErrorになり, brigadierは捕まえないのでサーバーが落ちる. */
    private CommandResult execute(
            CommandContext<CommandSourceStack> context,
            Function<CommandContext<CommandSourceStack>, CommandResult> action) {
        CommandSourceStack source = context.getSource();
        try {
            return allows(source) ? refusal.apply(source).orElseGet(() -> action.apply(context)) : DENIED;
        } catch (Exception | LinkageError e) {
            LOGGER.error("A discordbridge command failed", withoutMessages(e));
            return CRASHED;
        }
    }

    /** 例外の文にはトークンが入りうるので, 種類と場所だけを残す. */
    private static Throwable withoutMessages(Throwable error) {
        Throwable cause = error.getCause() == null ? null : withoutMessages(error.getCause());
        Throwable safe = new Throwable(error.getClass().getName(), cause);
        safe.setStackTrace(error.getStackTrace());
        return safe;
    }

    /** RCONは表示を区切らずにつなげるので, 複数の行は改行で区切って1回で送る. */
    private static int respond(CommandSourceStack source, CommandResult result) {
        Component text = Component.literal(String.join("\n", result.lines()));
        if (result.success()) {
            source.sendSuccess(() -> text, false);
            return Command.SINGLE_SUCCESS;
        }
        source.sendFailure(text);
        return 0;
    }
}
