package dev.sugawa.discordnotify.notification;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import dev.sugawa.discordnotify.discord.rest.DiscordTarget;
import dev.sugawa.discordnotify.discord.rest.OutgoingMessage;
import dev.sugawa.discordnotify.text.Placeholders;
import dev.sugawa.discordnotify.util.Immutable;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Builds the JSON of the notifications. */
public final class NotificationRenderer {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final String AVATAR_URL_PREFIX = "https://api.mcheads.org/head/";
    private static final String UNRESERVED_SYMBOLS = "-._~";

    private NotificationRenderer() {}

    /**
     * Fills the variables into the JSON of a notification.
     * Empty if it is disabled or invalid, which is logged. Mentions are always forbidden, and text is cut to the limits of Discord.
     */
    public static Optional<OutgoingMessage> render(
            ConfigValues config, NotificationType type, DiscordTarget target, Map<String, String> variables) {
        if (!config.get(ConfigItems.enabled(type))) {
            return Optional.empty();
        }
        ConfigItem<String> jsonItem = ConfigItems.json(type);
        String json = Placeholders.expandJson(config.get(jsonItem), variables);
        try {
            JsonObject message = NotificationJson.parseObject(json);
            NotificationJson.forbidMentions(message);
            DiscordLimits.truncate(message);
            return Optional.of(new OutgoingMessage(target, message.toString()));
        } catch (NotificationJson.InvalidJsonException e) {
            LOGGER.error(
                    "The {} notification was not sent: {} is invalid: {}",
                    type.key(),
                    String.join(".", jsonItem.path()),
                    e.getMessage());
            return Optional.empty();
        }
    }

    /** The variables displayName and avatarUrl of a player. avatarUrl comes from the profile name. */
    public static Map<String, String> playerVariables(PlayerInfo player) {
        return Immutable.map("displayName", player.displayName(), "avatarUrl", avatarUrl(player.name()));
    }

    private static String avatarUrl(String profileName) {
        return AVATAR_URL_PREFIX + percentEncode(profileName);
    }

    private static String percentEncode(String text) {
        StringBuilder encoded = new StringBuilder();
        for (byte b : text.getBytes(StandardCharsets.UTF_8)) {
            char c = (char) (b & 0xff);
            if (isUnreserved(c)) {
                encoded.append(c);
            } else {
                encoded.append('%').append(String.format("%02X", b & 0xff));
            }
        }
        return encoded.toString();
    }

    private static boolean isUnreserved(char c) {
        boolean alphanumeric = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
        return alphanumeric || UNRESERVED_SYMBOLS.indexOf(c) >= 0;
    }
}
