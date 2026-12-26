package dev.sugawa.discordbridge.forge1710;

import dev.sugawa.discordbridge.command.CommandResult;
import dev.sugawa.discordbridge.command.CommandService;
import java.time.Duration;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.rcon.RConConsoleSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.util.FakePlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 通常のコマンド応答は実行者だけへ返す. 管理者への転送や引数のログ出力をしない. */
final class LegacyCommand extends CommandBase {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private final MinecraftServer server;
    private final CommandService commands;
    private final ServerTasks tasks;
    private final LegacyCommandDispatcher dispatcher;
    private final LegacyCommandExecution execution;

    /** サーバーとcoreのコマンドを受け取る. */
    LegacyCommand(MinecraftServer server, CommandService commands, ServerTasks tasks) {
        this.server = server;
        this.commands = commands;
        this.tasks = tasks;
        dispatcher = new LegacyCommandDispatcher(
                commands, failure -> LOGGER.error("A discordbridge command failed", failure));
        execution = new LegacyCommandExecution(
                tasks,
                Duration.ofSeconds(10),
                failure -> LOGGER.error("A discordbridge command dispatch failed", failure));
    }

    @Override
    public String getCommandName() {
        return "discordbridge";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/discordbridge help";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return tasks.isOwnerThread() ? commands.requiredLevel() : 4;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        // RCON asks on its worker thread; processCommand performs the definitive check on the server thread.
        return !tasks.isOwnerThread() || sender.canCommandSenderUseCommand(commands.requiredLevel(), getCommandName());
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String[] arguments = args.clone();
        CommandResult result = execution.execute(() -> dispatcher.execute(
                level -> sender.canCommandSenderUseCommand(level, getCommandName()), origin(sender), arguments));
        // RCON joins separate messages without separators, so send one text with newlines.
        sender.addChatMessage(new ChatComponentText(String.join("\n", result.lines())));
    }

    private LegacyCommandDispatcher.Origin origin(ICommandSender sender) {
        if (sender == server || sender instanceof RConConsoleSource) {
            return LegacyCommandDispatcher.Origin.CONSOLE;
        }
        if (sender instanceof EntityPlayerMP player
                && !(player instanceof FakePlayer)
                && server.getConfigurationManager().playerEntityList.contains(player)) {
            return LegacyCommandDispatcher.Origin.PLAYER;
        }
        return LegacyCommandDispatcher.Origin.AUTOMATION;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (!tasks.isOwnerThread() || !canCommandSenderUseCommand(sender) || args.length == 0) {
            return List.of();
        }
        List<String> choices = List.of();
        if (args.length == 1) {
            choices = commands.helpTopics();
        } else if (args.length == 2) {
            choices = switch (args[0]) {
                case "help" -> commands.helpTopics();
                case "bottoken" ->
                    origin(sender) == LegacyCommandDispatcher.Origin.AUTOMATION ? List.of() : List.of("set", "remove");
                case "channel" -> List.of("set", "get", "remove");
                case "message" -> commands.messageTypes();
                default -> List.of();
            };
        } else if (args.length == 3 && args[0].equals("message")) {
            choices = List.of("enable", "disable");
        }
        String prefix = args[args.length - 1];
        return choices.stream().filter(choice -> choice.startsWith(prefix)).toList();
    }
}
