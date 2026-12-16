package dev.sugawa.discordbridge.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/** Configの全ての項目. */
public final class ConfigItems {
    private static final String MINECRAFT = "minecraft";
    private static final String DISCORD = "discord";
    private static final String CHAT = "chat";
    private static final String ENABLED = "enabled";

    /** 通知の言語. */
    public static final ConfigItem<String> LANGUAGE = text(
            List.of(MINECRAFT, "language"),
            "en-US",
            "Language of the messages sent to Discord (e.g. `en-US`, `ja-JP`)");

    /** コマンドに要る権限レベル. */
    public static final ConfigItem<Integer> OP_PERMISSION = new ConfigItem<>(
            List.of(MINECRAFT, "op_permission"),
            Integer.class,
            3,
            "Minecraft op permission level required to run DiscordBridge commands"
                    + " (1: moderator, 2: gamemaster, 3: admin (default), 4: owner)",
            level -> level >= 1 && level <= 4);

    /** プレイヤーにbottokenコマンドを許すか. コマンドでは変えられない. */
    public static final ConfigItem<Boolean> ALLOW_PLAYER_SETUP_BOT_TOKEN = flag(
            List.of(MINECRAFT, "allow_player_setup_bot_token"),
            false,
            "Whether players with op_permission can set and remove the Discord bot token with commands"
                    + " (if true, the token they type stays in `command_history.txt` on their PC)");

    /** Botのトークン. */
    public static final ConfigItem<String> BOT_TOKEN = text(List.of(DISCORD, "bot_token"), "", "Discord bot token");

    /** 通知先のチャンネルID. */
    public static final ConfigItem<String> CHANNEL_ID =
            text(List.of(DISCORD, "channel_id"), "", "ID of the Discord channel to send notifications to");

    /** Botのメッセージを無視するか. */
    public static final ConfigItem<Boolean> IGNORE_BOT =
            flag(List.of(DISCORD, "ignore_bot"), true, "Whether to ignore messages from Discord bots");

    /** DiscordのチャットをMinecraftに送るか. */
    public static final ConfigItem<Boolean> DISCORD_CHAT_ENABLED =
            flag(List.of(DISCORD, CHAT, ENABLED), true, "Whether to send Discord messages to Minecraft");

    /** Minecraftに送るチャットの書式. */
    public static final ConfigItem<String> DISCORD_CHAT_FORMAT = text(
            List.of(DISCORD, CHAT, "format"),
            "<${displayName}> ${message}",
            "Format of the chat messages sent to Minecraft");

    private static final Map<NotificationType, ConfigItem<Boolean>> NOTIFICATION_ENABLED =
            byType(type -> flag(List.of(MINECRAFT, type.key(), ENABLED), true, "Whether to send this notification"));

    private static final Map<NotificationType, ConfigItem<String>> NOTIFICATION_JSON =
            byType(type -> text(List.of(MINECRAFT, type.key(), "json"), NotificationDefaults.json(type), ""));

    private static final List<ConfigItem<?>> ALL = collectAll();
    private static final Map<List<String>, String> SECTION_COMMENTS = collectSectionComments();
    private static final Map<String, ConfigItem<Boolean>> TOGGLES = collectToggles();

    private ConfigItems() {}

    /** 通知するか. */
    public static ConfigItem<Boolean> enabled(NotificationType type) {
        return NOTIFICATION_ENABLED.get(type);
    }

    /** 通知のjson. */
    public static ConfigItem<String> json(NotificationType type) {
        return NOTIFICATION_JSON.get(type);
    }

    /** 全ての項目. ファイルに書く順. */
    public static List<ConfigItem<?>> all() {
        return ALL;
    }

    /** 説明のあるテーブルのパスと説明. */
    public static Map<List<String>, String> sectionComments() {
        return SECTION_COMMENTS;
    }

    /** messageコマンドの名前 (discordchatを含む) とenabledの項目. */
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
        List<ConfigItem<?>> items = new ArrayList<>(List.of(LANGUAGE, OP_PERMISSION, ALLOW_PLAYER_SETUP_BOT_TOKEN));
        for (NotificationType type : NotificationType.values()) {
            items.add(enabled(type));
            items.add(json(type));
        }
        items.addAll(List.of(BOT_TOKEN, CHANNEL_ID, IGNORE_BOT, DISCORD_CHAT_ENABLED, DISCORD_CHAT_FORMAT));
        return List.copyOf(items);
    }

    private static Map<List<String>, String> collectSectionComments() {
        Map<List<String>, String> comments = new LinkedHashMap<>();
        for (NotificationType type : NotificationType.values()) {
            comments.put(List.of(MINECRAFT, type.key()), NotificationDefaults.comment(type));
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
