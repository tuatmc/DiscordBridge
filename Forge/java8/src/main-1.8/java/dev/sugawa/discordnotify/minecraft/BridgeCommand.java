package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.EventGuard;
import dev.sugawa.discordnotify.command.CommandResult;
import dev.sugawa.discordnotify.command.CommandService;
import dev.sugawa.discordnotify.command.legacy.CommandLine;
import dev.sugawa.discordnotify.command.legacy.CommandLine.Origin;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.network.rcon.RConConsoleSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

/** The discordnotify command. The game checks the required level before it runs the command. */
final class BridgeCommand extends CommandBase {
    private final CommandService commands;
    private final CommandLine commandLine;
    private final OnlinePlayers players;

    /** Takes what the commands do, and the players who can type them. */
    BridgeCommand(CommandService commands, OnlinePlayers players) {
        this.commands = commands;
        this.commandLine = new CommandLine(commands);
        this.players = players;
    }

    @Override
    public String getCommandName() {
        return "discordnotify";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/discordnotify help";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return commands.requiredLevel();
    }

    /** Never throws, because the game would log the whole command, which can contain the token. */
    @Override
    public void processCommand(ICommandSender sender, String[] words) {
        EventGuard.run("run a command", () -> respond(sender, commandLine.run(Arrays.asList(words), originOf(sender))));
    }

    /** The game does not check the level here. */
    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] words, BlockPos position) {
        return canCommandSenderUseCommand(sender)
                ? commandLine.complete(Arrays.asList(words), originOf(sender))
                : Collections.emptyList();
    }

    private Origin originOf(ICommandSender sender) {
        if (sender instanceof MinecraftServer || sender instanceof RConConsoleSource) {
            return Origin.CONSOLE;
        }
        return players.isOnline(sender) ? Origin.PLAYER : Origin.OTHER;
    }

    /** Sends all lines at once, because RCON joins separate messages without a line break. */
    private static void respond(ICommandSender sender, CommandResult result) {
        IChatComponent text = new ChatComponentText(String.join("\n", result.lines()));
        if (!result.success()) {
            text.getChatStyle().setColor(EnumChatFormatting.RED);
        }
        sender.addChatMessage(text);
    }
}
