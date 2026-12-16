package dev.sugawa.discordbridge.command;

import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import java.util.ArrayList;
import java.util.List;

/** コマンドの一覧と使い方の文. */
final class CommandHelp {
    /** プレイヤーにbottokenを許す方法. */
    static final String HOW_TO_ALLOW_PLAYERS =
            "To allow it, edit config/discordbridge-server.toml, set allow_player_setup_bot_token = true"
                    + " under [minecraft], then run \"discordbridge reload\".";

    private static final String PLAYERS_NEED_SETTING = " (players need allow_player_setup_bot_token = true)";

    private static final List<Topic> TOPICS = List.of(
            new Topic(
                    "help",
                    List.of(
                            new Usage("help", "Show the list of DiscordBridge commands"),
                            new Usage("help <command>", "Show how to use a command")),
                    List.of()),
            new Topic(
                    "language",
                    List.of(new Usage(
                            "language <language>",
                            "Set the language of the death messages and advancement names sent to Discord")),
                    List.of("Examples: en-US, ja-JP", "The texts in \"json\" of the config file are not translated.")),
            new Topic(
                    "bottoken",
                    List.of(
                            new Usage("bottoken set <token>", "Set the Discord bot token" + PLAYERS_NEED_SETTING),
                            new Usage("bottoken remove", "Remove the Discord bot token" + PLAYERS_NEED_SETTING)),
                    List.of(
                            "The server console and RCON can always run these commands. Players cannot by default.",
                            HOW_TO_ALLOW_PLAYERS,
                            "A token typed in the game stays in command_history.txt on the player's PC.")),
            new Topic(
                    "channel",
                    List.of(
                            new Usage("channel set <channel_id>", "Set the Discord channel to send notifications to"),
                            new Usage("channel get", "Show the ID and name of the Discord channel"),
                            new Usage("channel remove", "Remove the Discord channel")),
                    List.of("To get the ID, turn on Developer Mode in Discord,"
                            + " right-click the channel and select \"Copy Channel ID\".")),
            new Topic(
                    "reload",
                    List.of(new Usage("reload", "Reload the DiscordBridge settings")),
                    List.of("Use this after editing the config file by hand.")),
            new Topic(
                    "message",
                    List.of(new Usage("message <type> [enable|disable]", "Enable or disable a type of message")),
                    messageNotes()));

    private CommandHelp() {}

    /** 使い方を説明できるコマンドの名前. */
    static List<String> topics() {
        return TOPICS.stream().map(Topic::name).toList();
    }

    /** 全てのコマンドの一覧. */
    static List<String> overview() {
        List<String> lines = new ArrayList<>(List.of("DiscordBridge commands:"));
        TOPICS.forEach(topic -> lines.addAll(topic.usageLines()));
        return lines;
    }

    /** コマンドの使い方. 知らない名前なら空. */
    static List<String> describe(String name) {
        return TOPICS.stream()
                .filter(topic -> topic.name().equals(name))
                .findFirst()
                .map(Topic::lines)
                .orElse(List.of());
    }

    private static List<String> messageNotes() {
        List<String> lines =
                new ArrayList<>(List.of("Without enable or disable, the current setting is shown.", "Types:"));
        ConfigItems.toggles().forEach((type, item) -> lines.add("  " + type + " - " + describeToggle(item)));
        return lines;
    }

    private static String describeToggle(ConfigItem<Boolean> item) {
        List<String> section = item.path().subList(0, item.path().size() - 1);
        return ConfigItems.sectionComments().getOrDefault(section, item.comment());
    }

    private record Usage(String arguments, String description) {
        String line() {
            return "discordbridge " + arguments + " - " + description;
        }
    }

    private record Topic(String name, List<Usage> usages, List<String> notes) {
        List<String> usageLines() {
            return usages.stream().map(Usage::line).toList();
        }

        List<String> lines() {
            List<String> lines = new ArrayList<>(usageLines());
            lines.addAll(notes);
            return lines;
        }
    }
}
