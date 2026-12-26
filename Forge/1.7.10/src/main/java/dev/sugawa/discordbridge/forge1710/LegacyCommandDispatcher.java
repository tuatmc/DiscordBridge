package dev.sugawa.discordbridge.forge1710;

import dev.sugawa.discordbridge.command.CommandResult;
import dev.sugawa.discordbridge.command.CommandService;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

/** Brigadierのない1.7.10用の構文と権限判定. Minecraftから独立してテストできる. */
final class LegacyCommandDispatcher {
    /** 実際にコマンドを入力した送り手. */
    enum Origin {
        /** サーバーコンソールまたはRCON. */
        CONSOLE,
        /** 参加中の実プレイヤー. */
        PLAYER,
        /** コマンドブロックやFakePlayerなど. */
        AUTOMATION
    }

    private static final CommandResult DENIED =
            new CommandResult(false, List.of("You do not have permission to use this command here."));
    private static final CommandResult CRASHED =
            new CommandResult(false, List.of("The command failed unexpectedly. See the server log."));

    private final CommandService commands;
    private final Consumer<Throwable> failures;

    /** coreのコマンドと, 秘密を除去した例外の送り先を渡す. */
    LegacyCommandDispatcher(CommandService commands, Consumer<Throwable> failures) {
        this.commands = commands;
        this.failures = failures;
    }

    /** 現時点の権限を確かめ, 結果を返す. 入力内容はログへ出さない. */
    CommandResult execute(IntPredicate permission, Origin origin, String[] args) {
        try {
            if (!permission.test(commands.requiredLevel())) {
                return DENIED;
            }
            if (args.length == 0) {
                return commands.help();
            }
            return switch (args[0]) {
                case "help" -> args.length == 1 ? commands.help() : commands.help(rest(args, 1));
                case "language" -> args.length >= 2 ? commands.setLanguage(rest(args, 1)) : usage("language");
                case "reload" -> args.length == 1 ? commands.reload() : usage("reload");
                case "channel" -> channel(args);
                case "message" -> message(args);
                case "bottoken" -> botToken(permission, origin, args);
                default -> usage("");
            };
        } catch (Exception | LinkageError failure) {
            failures.accept(SafeFailure.withoutMessages(failure));
            return CRASHED;
        }
    }

    private CommandResult botToken(IntPredicate permission, Origin origin, String[] args) {
        if (origin == Origin.AUTOMATION || origin == Origin.CONSOLE && !permission.test(4)) {
            return DENIED;
        }
        if (origin == Origin.PLAYER) {
            var refusal = commands.botTokenRefusalForPlayers();
            if (refusal.isPresent()) {
                return refusal.get();
            }
        }
        if (args.length >= 3 && args[1].equals("set")) {
            return commands.setBotToken(rest(args, 2));
        }
        if (args.length == 2 && args[1].equals("remove")) {
            return commands.removeBotToken();
        }
        return usage("bottoken");
    }

    private CommandResult channel(String[] args) {
        if (args.length >= 3 && args[1].equals("set")) {
            return commands.setChannel(rest(args, 2));
        }
        if (args.length == 2) {
            return switch (args[1]) {
                case "get" -> commands.getChannel();
                case "remove" -> commands.removeChannel();
                default -> usage("channel");
            };
        }
        return usage("channel");
    }

    private CommandResult message(String[] args) {
        if (args.length == 2) {
            return commands.getMessage(args[1]);
        }
        if (args.length == 3 && (args[2].equals("enable") || args[2].equals("disable"))) {
            return commands.setMessage(args[1], args[2].equals("enable"));
        }
        return usage("message");
    }

    private CommandResult usage(String topic) {
        CommandResult help = topic.isEmpty() ? commands.help() : commands.help(topic);
        return new CommandResult(false, help.lines());
    }

    private static String rest(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }
}
