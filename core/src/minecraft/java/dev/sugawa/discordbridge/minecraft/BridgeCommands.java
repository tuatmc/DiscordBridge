package dev.sugawa.discordbridge.minecraft;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import dev.sugawa.discordbridge.command.CommandResult;
import dev.sugawa.discordbridge.command.CommandService;
import dev.sugawa.discordbridge.minecraft.version.PermissionLevels;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;

/** discordbridgeコマンドの登録. */
public final class BridgeCommands {
    private static final int OWNER_LEVEL = 4;

    private final CommandService commands;
    private final CommandRunner normal;
    private final CommandRunner consoleOnly;

    private BridgeCommands(CommandService commands) {
        this.commands = commands;
        this.normal = new CommandRunner(this::isPermitted);
        this.consoleOnly = new CommandRunner(this::isConsole);
    }

    /** コマンドを登録する. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandService commands) {
        BridgeCommands bridgeCommands = new BridgeCommands(commands);
        bridgeCommands.showUsageForUnexpectedInput(dispatcher.register(bridgeCommands.root()));
    }

    private void showUsageForUnexpectedInput(CommandNode<CommandSourceStack> root) {
        UnexpectedInput unexpectedInput = new UnexpectedInput(consoleOnly::allows);
        root.getChildren()
                .forEach(
                        branch -> unexpectedInput.catchUnder(branch, showUsage(() -> commands.help(branch.getName()))));
        unexpectedInput.catchDirectlyUnder(root, showUsage(commands::help));
    }

    private Command<CommandSourceStack> showUsage(Supplier<CommandResult> usage) {
        return normal.run(context -> new CommandResult(false, usage.get().lines()));
    }

    private boolean isPermitted(CommandSourceStack source) {
        return PermissionLevels.has(source, commands.requiredLevel());
    }

    private boolean isConsole(CommandSourceStack source) {
        return source.getEntity() == null && PermissionLevels.has(source, OWNER_LEVEL);
    }

    private LiteralArgumentBuilder<CommandSourceStack> root() {
        return literal("discordbridge")
                .requires(normal::allows)
                .then(help())
                .then(language())
                .then(botToken())
                .then(channel())
                .then(literal("reload").executes(normal.run(context -> commands.reload())))
                .then(message());
    }

    private LiteralArgumentBuilder<CommandSourceStack> help() {
        return literal("help")
                .executes(normal.run(context -> commands.help()))
                .then(text("command")
                        .suggests(suggest(commands::helpTopics))
                        .executes(normal.run(context -> commands.help(read(context, "command")))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> language() {
        return literal("language")
                .then(text("language")
                        .executes(normal.run(context -> commands.setLanguage(read(context, "language")))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> botToken() {
        return literal("bottoken")
                .requires(consoleOnly::allows)
                .then(literal("set")
                        .then(text("token")
                                .executes(consoleOnly.run(context -> commands.setBotToken(read(context, "token"))))))
                .then(literal("remove").executes(consoleOnly.run(context -> commands.removeBotToken())));
    }

    private LiteralArgumentBuilder<CommandSourceStack> channel() {
        return literal("channel")
                .then(literal("set")
                        .then(text("channel_id")
                                .executes(normal.run(context -> commands.setChannel(read(context, "channel_id"))))))
                .then(literal("get").executes(normal.run(context -> commands.getChannel())))
                .then(literal("remove").executes(normal.run(context -> commands.removeChannel())));
    }

    private LiteralArgumentBuilder<CommandSourceStack> message() {
        return literal("message")
                .then(argument("type", StringArgumentType.word())
                        .suggests(suggest(commands::messageTypes))
                        .executes(normal.run(context -> commands.getMessage(read(context, "type"))))
                        .then(toggle("enable", true))
                        .then(toggle("disable", false)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> toggle(String name, boolean enabled) {
        return literal(name).executes(normal.run(context -> commands.setMessage(read(context, "type"), enabled)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> text(String name) {
        return argument(name, StringArgumentType.greedyString());
    }

    private static String read(CommandContext<CommandSourceStack> context, String name) {
        return StringArgumentType.getString(context, name);
    }

    private static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return (context, builder) -> SharedSuggestionProvider.suggest(candidates.get(), builder);
    }
}
