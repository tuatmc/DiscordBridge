package dev.sugawa.discordnotify.command;

import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.util.Immutable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/** The list of the commands and how to use them. */
final class CommandHelp {
    /** How to allow bottoken for players. */
    static final String HOW_TO_ALLOW_PLAYERS =
            "To allow it, edit config/discordnotify-server.toml, set allow_player_setup_bot_token = true"
                    + " under [minecraft], then run \"discordnotify reload\".";

    private static final String PLAYERS_NEED_SETTING = " (players need allow_player_setup_bot_token = true)";

    private static final List<Topic> TOPICS = Immutable.list(
            new Topic(
                    "help",
                    Immutable.list(
                            new Usage("help", "Show the list of DiscordNotify commands"),
                            new Usage("help <command>", "Show how to use a command")),
                    Collections.emptyList()),
            new Topic(
                    "language",
                    Immutable.list(new Usage(
                            "language <language>",
                            "Set the language of the death messages and advancement names sent to Discord")),
                    Immutable.list(
                            "Examples: en-US, ja-JP", "The texts in \"json\" of the config file are not translated.")),
            new Topic(
                    "bottoken",
                    Immutable.list(
                            new Usage("bottoken set <token>", "Set the Discord bot token" + PLAYERS_NEED_SETTING),
                            new Usage("bottoken remove", "Remove the Discord bot token" + PLAYERS_NEED_SETTING)),
                    Immutable.list(
                            "The server console and RCON can always run these commands. Players cannot by default.",
                            HOW_TO_ALLOW_PLAYERS,
                            "A token typed in the game stays in command_history.txt on the player's PC.")),
            new Topic(
                    "channel",
                    Immutable.list(
                            new Usage("channel set <channel_id>", "Set the Discord channel to send notifications to"),
                            new Usage("channel get", "Show the ID and name of the Discord channel"),
                            new Usage("channel remove", "Remove the Discord channel")),
                    Immutable.list("To get the ID, turn on Developer Mode in Discord,"
                            + " right-click the channel and select \"Copy Channel ID\".")),
            new Topic(
                    "reload",
                    Immutable.list(new Usage("reload", "Reload the DiscordNotify settings")),
                    Immutable.list("Use this after editing the config file by hand.")),
            new Topic(
                    "message",
                    Immutable.list(new Usage("message <type> [enable|disable]", "Enable or disable a type of message")),
                    messageNotes()));

    private CommandHelp() {}

    /** Names of the commands that have a description. */
    static List<String> topics() {
        return TOPICS.stream().map(Topic::name).collect(Collectors.toList());
    }

    /** The list of all commands. */
    static List<String> overview() {
        List<String> lines = new ArrayList<>(Collections.singletonList("DiscordNotify commands:"));
        TOPICS.forEach(topic -> lines.addAll(topic.usageLines()));
        return lines;
    }

    /** How to use a command. Empty for an unknown name. */
    static List<String> describe(String name) {
        return TOPICS.stream()
                .filter(topic -> topic.name().equals(name))
                .findFirst()
                .map(Topic::lines)
                .orElse(Collections.emptyList());
    }

    private static List<String> messageNotes() {
        List<String> lines =
                new ArrayList<>(Immutable.list("Without enable or disable, the current setting is shown.", "Types:"));
        ConfigItems.toggles().forEach((type, item) -> lines.add("  " + type + " - " + describeToggle(item)));
        return lines;
    }

    private static String describeToggle(ConfigItem<Boolean> item) {
        List<String> section = item.path().subList(0, item.path().size() - 1);
        return ConfigItems.sectionComments().getOrDefault(section, item.comment());
    }

    private static final class Usage {
        private final String arguments;
        private final String description;

        Usage(String arguments, String description) {
            this.arguments = arguments;
            this.description = description;
        }

        String line() {
            return "discordnotify " + arguments + " - " + description;
        }
    }

    private static final class Topic {
        private final String name;
        private final List<Usage> usages;
        private final List<String> notes;

        Topic(String name, List<Usage> usages, List<String> notes) {
            this.name = name;
            this.usages = usages;
            this.notes = notes;
        }

        String name() {
            return name;
        }

        List<String> usageLines() {
            return usages.stream().map(Usage::line).collect(Collectors.toList());
        }

        List<String> lines() {
            List<String> lines = new ArrayList<>(usageLines());
            lines.addAll(notes);
            return lines;
        }
    }
}
