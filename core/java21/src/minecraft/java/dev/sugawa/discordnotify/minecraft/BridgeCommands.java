package dev.sugawa.discordnotify.minecraft;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.CommandNode;
import dev.sugawa.discordnotify.command.CommandResult;
import dev.sugawa.discordnotify.command.CommandService;
import dev.sugawa.discordnotify.minecraft.version.CommandRequirements;
import dev.sugawa.discordnotify.minecraft.version.PermissionLevels;
import dev.sugawa.discordnotify.minecraft.version.TextArguments;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;

/** Registers the discordnotify command. */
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

    /** Registers the command. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandService commands) {
        register(dispatcher, commands, source -> source.isPlayer() && CommandOrigin.isEnteredByUser(source));
    }

    /** Registers the command with another test for players. */
    static void register(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandService commands,
            Predicate<CommandSourceStack> isPlayer) {
        BridgeCommands bridgeCommands = new BridgeCommands(commands, isPlayer);
        bridgeCommands.showUsageForUnexpectedInput(dispatcher.register(bridgeCommands.root()));
    }

    private void showUsageForUnexpectedInput(CommandNode<CommandSourceStack> root) {
        UnexpectedInput forBotTokenUsers = new UnexpectedInput(visibleTo(botTokenUsers));
        UnexpectedInput forConsole = new UnexpectedInput(
                CommandRequirements.hiddenFromClients(BridgeCommands::isConsole, () -> OWNER_LEVEL));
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

    private Predicate<CommandSourceStack> visibleTo(CommandRunner users) {
        return CommandRequirements.of(users::allows, commands::requiredLevel);
    }

    private boolean isPermitted(CommandSourceStack source) {
        return PermissionLevels.has(source, commands.requiredLevel());
    }

    private static boolean isConsole(CommandSourceStack source) {
        return source.getEntity() == null
                && PermissionLevels.has(source, OWNER_LEVEL)
                && CommandOrigin.isEnteredByUser(source);
    }

    private LiteralArgumentBuilder<CommandSourceStack> root() {
        return literal("discordnotify")
                .requires(visibleTo(normal))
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
                        .suggests(TextArguments.suggest(commands::helpTopics))
                        .executes(normal.run(context -> commands.help(read(context, "command")))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> language() {
        return literal("language")
                .then(text("language")
                        .executes(normal.run(context -> commands.setLanguage(read(context, "language")))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> botToken() {
        return literal(BOT_TOKEN)
                .requires(visibleTo(botTokenUsers))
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
                .then(argument("type", TextArguments.WORD)
                        .suggests(TextArguments.suggest(commands::messageTypes))
                        .executes(normal.run(context -> commands.getMessage(read(context, "type"))))
                        .then(toggle("enable", true))
                        .then(toggle("disable", false)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> toggle(String name, boolean enabled) {
        return literal(name).executes(normal.run(context -> commands.setMessage(read(context, "type"), enabled)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> text(String name) {
        return argument(name, TextArguments.rest());
    }

    private static String read(CommandContext<CommandSourceStack> context, String name) {
        return StringArgumentType.getString(context, name);
    }
}
