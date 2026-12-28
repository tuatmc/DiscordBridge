package dev.sugawa.discordnotify.config;

import dev.sugawa.discordnotify.util.Immutable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/** All items of the config. */
public final class ConfigItems {
    private static final String MINECRAFT = "minecraft";
    private static final String DISCORD = "discord";
    private static final String CHAT = "chat";
    private static final String ENABLED = "enabled";

    /** Language of the notifications. */
    public static final ConfigItem<String> LANGUAGE = text(
            Immutable.list(MINECRAFT, "language"),
            "en-US",
            "Language of the messages sent to Discord (e.g. `en-US`, `ja-JP`)");

    /** Permission level that commands need. */
    public static final ConfigItem<Integer> OP_PERMISSION = new ConfigItem<>(
            Immutable.list(MINECRAFT, "op_permission"),
            Integer.class,
            3,
            "Minecraft op permission level required to run DiscordNotify commands"
                    + " (1: moderator, 2: gamemaster, 3: admin (default), 4: owner)",
            level -> level >= 1 && level <= 4);

    /** Whether players may use bottoken. Commands cannot change it. */
    public static final ConfigItem<Boolean> ALLOW_PLAYER_SETUP_BOT_TOKEN = flag(
            Immutable.list(MINECRAFT, "allow_player_setup_bot_token"),
            false,
            "Whether players with op_permission can set and remove the Discord bot token with commands"
                    + " (if true, the token they type stays in `command_history.txt` on their PC)");

    /** Bot token. */
    public static final ConfigItem<String> BOT_TOKEN =
            text(Immutable.list(DISCORD, "bot_token"), "", "Discord bot token");

    /** Channel of the notifications. */
    public static final ConfigItem<String> CHANNEL_ID =
            text(Immutable.list(DISCORD, "channel_id"), "", "ID of the Discord channel to send notifications to");

    /** Whether to ignore messages of bots. */
    public static final ConfigItem<Boolean> IGNORE_BOT =
            flag(Immutable.list(DISCORD, "ignore_bot"), true, "Whether to ignore messages from Discord bots");

    /** Whether to send the Discord chat to Minecraft. */
    public static final ConfigItem<Boolean> DISCORD_CHAT_ENABLED =
            flag(Immutable.list(DISCORD, CHAT, ENABLED), true, "Whether to send Discord messages to Minecraft");

    /** Format of the chat in Minecraft. */
    public static final ConfigItem<String> DISCORD_CHAT_FORMAT = text(
            Immutable.list(DISCORD, CHAT, "format"),
            "<${displayName}> ${message}",
            "Format of the chat messages sent to Minecraft");

    private static final Map<NotificationType, ConfigItem<Boolean>> NOTIFICATION_ENABLED = byType(
            type -> flag(Immutable.list(MINECRAFT, type.key(), ENABLED), true, "Whether to send this notification"));

    private static final Map<NotificationType, ConfigItem<String>> NOTIFICATION_JSON =
            byType(type -> text(Immutable.list(MINECRAFT, type.key(), "json"), NotificationDefaults.json(type), ""));

    private static final List<ConfigItem<?>> ALL = collectAll();
    private static final Map<List<String>, String> SECTION_COMMENTS = collectSectionComments();
    private static final Map<String, ConfigItem<Boolean>> TOGGLES = collectToggles();

    private ConfigItems() {}

    /** Whether to send a notification. */
    public static ConfigItem<Boolean> enabled(NotificationType type) {
        return NOTIFICATION_ENABLED.get(type);
    }

    /** The JSON of a notification. */
    public static ConfigItem<String> json(NotificationType type) {
        return NOTIFICATION_JSON.get(type);
    }

    /** All items, in the order of the file. */
    public static List<ConfigItem<?>> all() {
        return ALL;
    }

    /** Paths and comments of the tables that have one. */
    public static Map<List<String>, String> sectionComments() {
        return SECTION_COMMENTS;
    }

    /** The enabled items by their names in the message command, which include discordchat. */
    public static Map<String, ConfigItem<Boolean>> toggles() {
        return TOGGLES;
    }

    private static ConfigItem<String> text(List<String> path, String defaultValue, String comment) {
        return new ConfigItem<>(path, String.class, defaultValue, comment, anyValue());
    }

    private static ConfigItem<Boolean> flag(List<String> path, boolean defaultValue, String comment) {
        return new ConfigItem<>(path, Boolean.class, defaultValue, comment, anyValue());
    }

    private static <T> Predicate<T> anyValue() {
        return value -> true;
    }

    private static <T> Map<NotificationType, T> byType(Function<NotificationType, T> create) {
        Map<NotificationType, T> items = new LinkedHashMap<>();
        for (NotificationType type : NotificationType.values()) {
            items.put(type, create.apply(type));
        }
        return Collections.unmodifiableMap(items);
    }

    private static List<ConfigItem<?>> collectAll() {
        List<ConfigItem<?>> items =
                new ArrayList<>(Immutable.list(LANGUAGE, OP_PERMISSION, ALLOW_PLAYER_SETUP_BOT_TOKEN));
        for (NotificationType type : NotificationType.values()) {
            items.add(enabled(type));
            items.add(json(type));
        }
        items.addAll(Immutable.list(BOT_TOKEN, CHANNEL_ID, IGNORE_BOT, DISCORD_CHAT_ENABLED, DISCORD_CHAT_FORMAT));
        return Immutable.copy(items);
    }

    private static Map<List<String>, String> collectSectionComments() {
        Map<List<String>, String> comments = new LinkedHashMap<>();
        for (NotificationType type : NotificationType.values()) {
            comments.put(Immutable.list(MINECRAFT, type.key()), NotificationDefaults.comment(type));
        }
        return Collections.unmodifiableMap(comments);
    }

    private static Map<String, ConfigItem<Boolean>> collectToggles() {
        Map<String, ConfigItem<Boolean>> toggles = new LinkedHashMap<>();
        NOTIFICATION_ENABLED.forEach((type, item) -> toggles.put(type.key(), item));
        toggles.put("discordchat", DISCORD_CHAT_ENABLED);
        return Collections.unmodifiableMap(toggles);
    }
}
