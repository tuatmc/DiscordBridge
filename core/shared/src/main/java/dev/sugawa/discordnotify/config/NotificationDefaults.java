package dev.sugawa.discordnotify.config;

/** Comments and default JSON of the notifications. */
final class NotificationDefaults {
    private static final String PLAYER_JOIN = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"author\": {\n"
            + "      \"name\": \"${displayName} joined the server!\",\n"
            + "      \"icon_url\": \"${avatarUrl}\"\n"
            + "    },\n"
            + "    \"color\": 3270169\n"
            + "  }]\n"
            + "}\n";

    private static final String PLAYER_LEAVE = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"author\": {\n"
            + "      \"name\": \"${displayName} left the server!\",\n"
            + "      \"icon_url\": \"${avatarUrl}\"\n"
            + "    },\n"
            + "    \"color\": 15476519\n"
            + "  }]\n"
            + "}\n";

    private static final String CHAT = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"author\": {\n"
            + "      \"name\": \"${displayName}\",\n"
            + "      \"icon_url\": \"${avatarUrl}\"\n"
            + "    },\n"
            + "    \"description\": \"${message}\"\n"
            + "  }]\n"
            + "}\n";

    private static final String ADVANCEMENT = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"author\": {\n"
            + "      \"name\": \"${displayName} has made the advancement [${advancementTitle}]!\",\n"
            + "      \"icon_url\": \"${avatarUrl}\"\n"
            + "    },\n"
            + "    \"color\": 16116070\n"
            + "  }]\n"
            + "}\n";

    private static final String DEATH = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"author\": {\n"
            + "      \"name\": \"${deathMessage}\",\n"
            + "      \"icon_url\": \"${avatarUrl}\"\n"
            + "    },\n"
            + "    \"color\": 0\n"
            + "  }]\n"
            + "}\n";

    private static final String SERVER_START = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"title\": \"The server has started! :white_check_mark:\",\n"
            + "    \"color\": 3270169\n"
            + "  }]\n"
            + "}\n";

    private static final String SERVER_STOP = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"title\": \"The server has stopped! :x:\",\n"
            + "    \"color\": 15476519\n"
            + "  }]\n"
            + "}\n";

    private static final String BOTRELOAD = ""
            + "{\n"
            + "  \"embeds\": [{\n"
            + "    \"title\": \"DiscordNotify settings have been reloaded! :repeat:\",\n"
            + "    \"color\": 0\n"
            + "  }]\n"
            + "}\n";

    private NotificationDefaults() {}

    /** The default JSON. */
    static String json(NotificationType type) {
        switch (type) {
            case PLAYER_JOIN:
                return PLAYER_JOIN;
            case PLAYER_LEAVE:
                return PLAYER_LEAVE;
            case CHAT:
                return CHAT;
            case ADVANCEMENT:
                return ADVANCEMENT;
            case DEATH:
                return DEATH;
            case SERVER_START:
                return SERVER_START;
            case SERVER_STOP:
                return SERVER_STOP;
            case BOTRELOAD:
                return BOTRELOAD;
            default:
                throw new IllegalArgumentException(type.name());
        }
    }

    /** The comment. */
    static String comment(NotificationType type) {
        switch (type) {
            case PLAYER_JOIN:
                return "Notification when a player joins the server";
            case PLAYER_LEAVE:
                return "Notification when a player leaves the server";
            case CHAT:
                return "Notification of chat messages";
            case ADVANCEMENT:
                return "Notification when a player makes an advancement";
            case DEATH:
                return "Notification when a player dies";
            case SERVER_START:
                return "Notification when the server starts";
            case SERVER_STOP:
                return "Notification when the server stops";
            case BOTRELOAD:
                return "Notification when the DiscordNotify settings are reloaded or the Discord bot token is set";
            default:
                throw new IllegalArgumentException(type.name());
        }
    }
}
