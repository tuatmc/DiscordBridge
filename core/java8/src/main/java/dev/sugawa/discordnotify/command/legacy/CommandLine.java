package dev.sugawa.discordnotify.command.legacy;

import dev.sugawa.discordnotify.command.CommandResult;
import dev.sugawa.discordnotify.command.CommandService;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The discordnotify command for Minecraft without Brigadier.
 * The caller checks the permission level of everyone but the console.
 */
public final class CommandLine {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final CommandResult DENIED = failure("You do not have permission to use this command here.");
    private static final CommandResult CRASHED = failure("The command failed unexpectedly. See the server log.");
    private static final String BOT_TOKEN = "bottoken";

    private final CommandService commands;
    private final CommandCompletion completion;

    /** Who entered a command. */
    public enum Origin {
        /** The server console or RCON. */
        CONSOLE,
        /** A player who typed it. */
        PLAYER,
        /** Command blocks, functions and everything else. */
        OTHER
    }

    /** Takes what the commands do. */
    public CommandLine(CommandService commands) {
        this.commands = commands;
        this.completion = new CommandCompletion(commands);
    }

    /** Runs the words after the name of the command. Unexpected input gives the usage. Never throws. */
    public CommandResult run(List<String> words, Origin origin) {
        try {
            return isBotToken(words) ? runBotToken(words, origin) : runCommand(words);
        } catch (RuntimeException | LinkageError e) {
            LOGGER.error("A discordnotify command failed", MessageFreeError.of(e));
            return CRASHED;
        }
    }

    /** Suggests the last word, which can be empty or incomplete. */
    public List<String> complete(List<String> words, Origin origin) {
        return origin == Origin.OTHER && isBotToken(words)
                ? Collections.emptyList()
                : completion.complete(words, origin != Origin.OTHER);
    }

    private static boolean isBotToken(List<String> words) {
        return !words.isEmpty() && words.get(0).equals(BOT_TOKEN);
    }

    private CommandResult runBotToken(List<String> words, Origin origin) {
        switch (origin) {
            case CONSOLE:
                return runCommand(words);
            case PLAYER:
                return commands.botTokenRefusalForPlayers().orElseGet(() -> runCommand(words));
            default:
                return DENIED;
        }
    }

    private CommandResult runCommand(List<String> words) {
        if (words.isEmpty()) {
            return usage(commands.help());
        }
        List<String> arguments = words.subList(1, words.size());
        switch (words.get(0)) {
            case "help":
                return arguments.isEmpty() ? commands.help() : commands.help(join(arguments));
            case "language":
                return takeText("language", arguments, commands::setLanguage);
            case BOT_TOKEN:
                return changeBotToken(arguments);
            case "channel":
                return useChannel(arguments);
            case "reload":
                return arguments.isEmpty() ? commands.reload() : usage(commands.help("reload"));
            case "message":
                return useMessage(arguments);
            default:
                return usage(commands.help());
        }
    }

    private CommandResult changeBotToken(List<String> arguments) {
        if (isOnly("remove", arguments)) {
            return commands.removeBotToken();
        }
        return setText(BOT_TOKEN, arguments, commands::setBotToken);
    }

    private CommandResult useChannel(List<String> arguments) {
        if (isOnly("get", arguments)) {
            return commands.getChannel();
        }
        if (isOnly("remove", arguments)) {
            return commands.removeChannel();
        }
        return setText("channel", arguments, commands::setChannel);
    }

    private CommandResult useMessage(List<String> arguments) {
        if (arguments.size() == 1) {
            return commands.getMessage(arguments.get(0));
        }
        if (arguments.size() == 2 && arguments.get(1).matches("enable|disable")) {
            return commands.setMessage(arguments.get(0), arguments.get(1).equals("enable"));
        }
        return usage(commands.help("message"));
    }

    private CommandResult setText(String topic, List<String> arguments, Function<String, CommandResult> action) {
        return !arguments.isEmpty() && arguments.get(0).equals("set")
                ? takeText(topic, arguments.subList(1, arguments.size()), action)
                : usage(commands.help(topic));
    }

    private CommandResult takeText(String topic, List<String> words, Function<String, CommandResult> action) {
        return words.isEmpty() ? usage(commands.help(topic)) : action.apply(join(words));
    }

    private static boolean isOnly(String word, List<String> arguments) {
        return arguments.size() == 1 && arguments.get(0).equals(word);
    }

    private static String join(List<String> words) {
        return String.join(" ", words);
    }

    private static CommandResult usage(CommandResult help) {
        return new CommandResult(false, help.lines());
    }

    private static CommandResult failure(String line) {
        return new CommandResult(false, Collections.singletonList(line));
    }
}
