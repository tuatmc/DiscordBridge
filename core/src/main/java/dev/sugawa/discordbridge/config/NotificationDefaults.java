package dev.sugawa.discordbridge.config;

/** 通知の説明と, 既定のjson. */
final class NotificationDefaults {
    private static final String PLAYER_JOIN = """
            {
              "embeds": [{
                "author": {
                  "name": "${displayName} joined the server!",
                  "icon_url": "${avatarUrl}"
                },
                "color": 3270169
              }]
            }
            """;

    private static final String PLAYER_LEAVE = """
            {
              "embeds": [{
                "author": {
                  "name": "${displayName} left the server!",
                  "icon_url": "${avatarUrl}"
                },
                "color": 15476519
              }]
            }
            """;

    private static final String CHAT = """
            {
              "embeds": [{
                "author": {
                  "name": "${displayName}",
                  "icon_url": "${avatarUrl}"
                },
                "description": "${message}"
              }]
            }
            """;

    private static final String ADVANCEMENT = """
            {
              "embeds": [{
                "author": {
                  "name": "${displayName} has made the advancement [${advancementTitle}]!",
                  "icon_url": "${avatarUrl}"
                },
                "color": 16116070
              }]
            }
            """;

    private static final String DEATH = """
            {
              "embeds": [{
                "author": {
                  "name": "${deathMessage}",
                  "icon_url": "${avatarUrl}"
                },
                "color": 0
              }]
            }
            """;

    private static final String SERVER_START = """
            {
              "embeds": [{
                "title": "The server has started! :white_check_mark:",
                "color": 3270169
              }]
            }
            """;

    private static final String SERVER_STOP = """
            {
              "embeds": [{
                "title": "The server has stopped! :x:",
                "color": 15476519
              }]
            }
            """;

    private static final String BOTRELOAD = """
            {
              "embeds": [{
                "title": "DiscordBridge settings have been reloaded! :repeat:",
                "color": 0
              }]
            }
            """;

    private NotificationDefaults() {}

    /** 既定のjson. */
    static String json(NotificationType type) {
        return switch (type) {
            case PLAYER_JOIN -> PLAYER_JOIN;
            case PLAYER_LEAVE -> PLAYER_LEAVE;
            case CHAT -> CHAT;
            case ADVANCEMENT -> ADVANCEMENT;
            case DEATH -> DEATH;
            case SERVER_START -> SERVER_START;
            case SERVER_STOP -> SERVER_STOP;
            case BOTRELOAD -> BOTRELOAD;
        };
    }

    /** 通知の説明. */
    static String comment(NotificationType type) {
        return switch (type) {
            case PLAYER_JOIN -> "Notification when a player joins the server";
            case PLAYER_LEAVE -> "Notification when a player leaves the server";
            case CHAT -> "Notification of chat messages";
            case ADVANCEMENT -> "Notification when a player makes an advancement";
            case DEATH -> "Notification when a player dies";
            case SERVER_START -> "Notification when the server starts";
            case SERVER_STOP -> "Notification when the server stops";
            case BOTRELOAD ->
                "Notification when the DiscordBridge settings are reloaded or the Discord bot token is set";
        };
    }
}
