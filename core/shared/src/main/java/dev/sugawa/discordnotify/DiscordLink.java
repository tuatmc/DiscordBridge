package dev.sugawa.discordnotify;

import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.config.NotificationType;
import dev.sugawa.discordnotify.discord.gateway.DiscordNames;
import dev.sugawa.discordnotify.discord.gateway.GatewayClient;
import dev.sugawa.discordnotify.discord.gateway.GatewayListener;
import dev.sugawa.discordnotify.discord.rest.DiscordTarget;
import dev.sugawa.discordnotify.discord.rest.MessageSender;
import dev.sugawa.discordnotify.discord.rest.OutgoingMessage;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.notification.NotificationRenderer;
import java.net.URI;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Sends to and receives from Discord. No method waits for the network. */
final class DiscordLink {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private final MessageSender sender;
    private final GatewayClient gateway;

    /** Does not connect yet. apiBase is the URL of the Discord API without a slash at the end. */
    DiscordLink(Transport transport, String userAgent, URI apiBase, GatewayListener listener) {
        sender = new MessageSender(transport, userAgent, apiBase);
        gateway = new GatewayClient(transport, userAgent, apiBase, listener);
    }

    /** Connects to the destination in the config. Without one, disconnects and logs how to set it. */
    void connect(ConfigValues config) {
        sender.start();
        Optional<DiscordTarget> target = DiscordTarget.from(config);
        if (target.isPresent()) {
            gateway.connect(target.get().botToken());
        } else {
            gateway.disconnect();
            LOGGER.warn("Not connected to Discord.{}", setupAdvice(config));
        }
    }

    /** Queues a notification. Does nothing without a destination or if the type is disabled. */
    void send(ConfigValues config, NotificationType type, Map<String, String> variables) {
        render(config, type, variables).ifPresent(sender::enqueue);
    }

    /** Sends the last notification at once and closes. Drops waiting messages. */
    void closeWith(ConfigValues config, NotificationType lastType) {
        gateway.disconnect();
        Optional<OutgoingMessage> last = render(config, lastType, Collections.emptyMap());
        if (last.isPresent()) {
            sender.stopWith(last.get());
        } else {
            sender.stop();
        }
    }

    /** Closes without sending. */
    void close() {
        gateway.disconnect();
        sender.stop();
    }

    /** Names of the current connection. */
    DiscordNames names() {
        return gateway.names();
    }

    private static Optional<OutgoingMessage> render(
            ConfigValues config, NotificationType type, Map<String, String> variables) {
        return DiscordTarget.from(config)
                .flatMap(target -> NotificationRenderer.render(config, type, target, variables));
    }

    private static String setupAdvice(ConfigValues config) {
        StringBuilder advice = new StringBuilder();
        if (config.get(ConfigItems.BOT_TOKEN).isEmpty()) {
            advice.append(" discord.bot_token is empty: run \"discordnotify bottoken set <token>\""
                    + " on the server console,"
                    + " or in the game if minecraft.allow_player_setup_bot_token is true.");
        }
        if (config.get(ConfigItems.CHANNEL_ID).isEmpty()) {
            advice.append(" discord.channel_id is empty: run \"discordnotify channel set <channel_id>\".");
        }
        return advice.toString();
    }
}
