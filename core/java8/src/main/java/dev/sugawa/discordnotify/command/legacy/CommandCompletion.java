package dev.sugawa.discordnotify.command.legacy;

import dev.sugawa.discordnotify.command.CommandService;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Suggests words of the discordnotify command. */
final class CommandCompletion {
    private final CommandService commands;

    /** Takes the source of the topics and types. */
    CommandCompletion(CommandService commands) {
        this.commands = commands;
    }

    /** What the last word can become, in alphabetical order. */
    List<String> complete(List<String> words, boolean showsBotToken) {
        if (words.isEmpty()) {
            return Collections.emptyList();
        }
        int last = words.size() - 1;
        String start = words.get(last).toLowerCase(Locale.ROOT);
        return candidates(words.subList(0, last), showsBotToken).stream()
                .filter(candidate -> candidate.startsWith(start))
                .sorted()
                .collect(Collectors.toList());
    }

    private List<String> candidates(List<String> before, boolean showsBotToken) {
        if (before.isEmpty()) {
            return names(showsBotToken);
        }
        if (before.size() == 1) {
            return firstArguments(before.get(0));
        }
        return before.size() == 2 && before.get(0).equals("message")
                ? Arrays.asList("enable", "disable")
                : Collections.emptyList();
    }

    private List<String> firstArguments(String name) {
        switch (name) {
            case "help":
                return commands.helpTopics();
            case "bottoken":
                return Arrays.asList("set", "remove");
            case "channel":
                return Arrays.asList("set", "get", "remove");
            case "message":
                return commands.messageTypes();
            default:
                return Collections.emptyList();
        }
    }

    private static List<String> names(boolean showsBotToken) {
        List<String> names = Arrays.asList("help", "language", "channel", "reload", "message", "bottoken");
        return showsBotToken ? names : names.subList(0, names.size() - 1);
    }
}
