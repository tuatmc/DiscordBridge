package dev.sugawa.discordbridge.notification;

import com.google.gson.JsonObject;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.config.NotificationType;
import dev.sugawa.discordbridge.discord.rest.DiscordTarget;
import dev.sugawa.discordbridge.discord.rest.OutgoingMessage;
import dev.sugawa.discordbridge.text.Placeholders;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 通知のjsonを組み立てる. */
public final class NotificationRenderer {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final String AVATAR_URL_PREFIX = "https://api.mcheads.org/head/";
    private static final String UNRESERVED_SYMBOLS = "-._~";

    private NotificationRenderer() {}

    /**
     * 通知のjsonを変数で置き換えて, 送れる形にする.
     * 無効な種類と, jsonの誤り (ログに出す) は空. メンションは常に禁止し, 文字数はDiscordの上限に収める.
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

    /** プレイヤーの変数 (displayName, avatarUrl). avatarUrlはプロフィール名から作る. */
    public static Map<String, String> playerVariables(PlayerInfo player) {
        return Map.of("displayName", player.displayName(), "avatarUrl", avatarUrl(player.name()));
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
