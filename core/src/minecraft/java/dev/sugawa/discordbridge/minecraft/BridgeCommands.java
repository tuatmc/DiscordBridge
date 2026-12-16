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
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;

/** discordbridgeコマンドの登録. */
public final class BridgeCommands {
    private static final String BOT_TOKEN = "bottoken";
    private static final int OWNER_LEVEL = 4;

    private final CommandService commands;
    private final CommandRunner normal;
    private final CommandRunner botTokenUsers;

    private BridgeCommands(CommandService commands, Predicate<CommandSourceStack> isPlayer) {
        this.commands = commands;
        this.normal = new CommandRunner(this::isPermitted);
        this.botTokenUsers = new CommandRunner(
                source -> isConsole(source) || isPlayer.test(source) && isPermitted(source),
                source -> isConsole(source) ? Optional.empty() : commands.botTokenRefusalForPlayers());
    }

    /** コマンドを登録する. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandService commands) {
        register(dispatcher, commands, CommandSourceStack::isPlayer);
    }

    /** プレイヤーかどうかの判定を変えて登録する. */
    static void register(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandService commands,
            Predicate<CommandSourceStack> isPlayer) {
        BridgeCommands bridgeCommands = new BridgeCommands(commands, isPlayer);
        bridgeCommands.showUsageForUnexpectedInput(dispatcher.register(bridgeCommands.root()));
    }

    private void showUsageForUnexpectedInput(CommandNode<CommandSourceStack> root) {
        UnexpectedInput forBotTokenUsers = new UnexpectedInput(botTokenUsers::allows);
        UnexpectedInput forConsole = new UnexpectedInput(BridgeCommands::isConsole);
        for (CommandNode<CommandSourceStack> branch : root.getChildren()) {
            String name = branch.getName();
            if (name.equals(BOT_TOKEN)) {
                forBotTokenUsers.catchUnder(branch, showBotTokenUsage());
            } else {
                forConsole.catchUnder(branch, showUsage(normal, () -> commands.help(name)));
            }
        }
        forConsole.catchDirectlyUnder(root, showUsage(normal, commands::help));
    }

    private Command<CommandSourceStack> showBotTokenUsage() {
        return showUsage(botTokenUsers, () -> commands.help(BOT_TOKEN));
    }

    private static Command<CommandSourceStack> showUsage(CommandRunner users, Supplier<CommandResult> usage) {
        return users.run(context -> new CommandResult(false, usage.get().lines()));
    }

    private boolean isPermitted(CommandSourceStack source) {
        return PermissionLevels.has(source, commands.requiredLevel());
    }

    private static boolean isConsole(CommandSourceStack source) {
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
        return literal(BOT_TOKEN)
                .requires(botTokenUsers::allows)
                .executes(showBotTokenUsage())
                .then(literal("set")
                        .executes(showBotTokenUsage())
                        .then(text("token")
                                .executes(botTokenUsers.run(context -> commands.setBotToken(read(context, "token"))))))
                .then(literal("remove").executes(botTokenUsers.run(context -> commands.removeBotToken())));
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
