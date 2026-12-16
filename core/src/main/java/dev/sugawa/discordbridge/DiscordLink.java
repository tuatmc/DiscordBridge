package dev.sugawa.discordbridge;

import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.config.NotificationType;
import dev.sugawa.discordbridge.discord.gateway.DiscordNames;
import dev.sugawa.discordbridge.discord.gateway.GatewayClient;
import dev.sugawa.discordbridge.discord.gateway.GatewayListener;
import dev.sugawa.discordbridge.discord.rest.DiscordTarget;
import dev.sugawa.discordbridge.discord.rest.MessageSender;
import dev.sugawa.discordbridge.discord.rest.OutgoingMessage;
import dev.sugawa.discordbridge.notification.NotificationRenderer;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Discordとの送受信. どのメソッドも通信を待たない. */
final class DiscordLink {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final MessageSender sender;
    private final GatewayClient gateway;

    /** まだ接続しない. apiBase はDiscordのAPIのURL (末尾の / は無し). */
    DiscordLink(HttpClient http, URI apiBase, GatewayListener listener) {
        sender = new MessageSender(http, apiBase);
        gateway = new GatewayClient(http, apiBase, listener);
    }

    /** Configの宛先に合わせて接続する. 宛先が無ければ閉じ, 設定の方法をログに出す. */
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

    /** 通知を送信待ちに加える. 宛先が無いか無効な種類なら送らない. */
    void send(ConfigValues config, NotificationType type, Map<String, String> variables) {
        render(config, type, variables).ifPresent(sender::enqueue);
    }

    /** 最後の通知をすぐに送って閉じる. 送信待ちは捨てる. */
    void closeWith(ConfigValues config, NotificationType lastType) {
        gateway.disconnect();
        render(config, lastType, Map.of()).ifPresentOrElse(sender::stopWith, sender::stop);
    }

    /** 何も送らずに閉じる. */
    void close() {
        gateway.disconnect();
        sender.stop();
    }

    /** 今の接続の名前の表. */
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
            advice.append(" discord.bot_token is empty: run \"discordbridge bottoken set <token>\""
                    + " on the server console,"
                    + " or in the game if minecraft.allow_player_setup_bot_token is true.");
        }
        if (config.get(ConfigItems.CHANNEL_ID).isEmpty()) {
            advice.append(" discord.channel_id is empty: run \"discordbridge channel set <channel_id>\".");
        }
        return advice.toString();
    }
}
