package dev.sugawa.discordbridge.discord.incoming;

import com.google.gson.JsonObject;
import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import dev.sugawa.discordbridge.discord.gateway.DiscordNames;
import dev.sugawa.discordbridge.text.Placeholders;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Discordのメッセージを, Minecraftのチャットに送る1行にする. */
public final class IncomingMessageFormatter {
    private static final Set<Integer> ACCEPTED_TYPES = Set.of(0, 19);
    private static final int MESSAGE_LIMIT = 256;

    private IncomingMessageFormatter() {}

    /** 送らないメッセージなら空. channel_id, ignore_bot, discord.chat.enabled, 自分のメッセージ, type の判定は全てここで行う. */
    public static Optional<ChatLine> format(
            JsonObject message, String selfUserId, DiscordNames names, ConfigValues config) {
        Optional<JsonObject> author = JsonFields.object(message, "author");
        if (author.isEmpty() || !shouldSend(message, author.get(), selfUserId, config)) {
            return Optional.empty();
        }
        String body = body(message, names);
        List<ChatLine.Attachment> attachments = Attachments.parse(message);
        if (body.isBlank() && attachments.isEmpty()) {
            return Optional.empty();
        }
        String name = ChatText.clean(DisplayNames.author(message, author.get()));
        return Optional.of(new ChatLine(chatText(config, name, body), attachments));
    }

    private static boolean shouldSend(JsonObject message, JsonObject author, String selfUserId, ConfigValues config) {
        return config.get(ConfigItems.DISCORD_CHAT_ENABLED)
                && isConfiguredChannel(message, config)
                && !isSelf(author, selfUserId)
                && isAcceptedType(message)
                && !(config.get(ConfigItems.IGNORE_BOT) && isBot(message, author));
    }

    private static boolean isConfiguredChannel(JsonObject message, ConfigValues config) {
        String configured = config.get(ConfigItems.CHANNEL_ID).trim();
        return !configured.isEmpty()
                && JsonFields.string(message, "channel_id")
                        .filter(configured::equals)
                        .isPresent();
    }

    private static boolean isSelf(JsonObject author, String selfUserId) {
        return selfUserId != null
                && !selfUserId.isEmpty()
                && JsonFields.string(author, "id").filter(selfUserId::equals).isPresent();
    }

    private static boolean isAcceptedType(JsonObject message) {
        return JsonFields.integer(message, "type")
                .filter(ACCEPTED_TYPES::contains)
                .isPresent();
    }

    private static boolean isBot(JsonObject message, JsonObject author) {
        return JsonFields.isTrue(author, "bot") || JsonFields.isPresent(message, "webhook_id");
    }

    private static String body(JsonObject message, DiscordNames names) {
        String content = JsonFields.string(message, "content").orElse("");
        String replaced = new DiscordMarkup(DisplayNames.mentioned(message), names).replace(content);
        return ChatText.truncate(ChatText.clean(replaced), MESSAGE_LIMIT);
    }

    private static String chatText(ConfigValues config, String displayName, String body) {
        Map<String, String> variables = Map.of("displayName", displayName, "message", body);
        return Placeholders.expand(config.get(ConfigItems.DISCORD_CHAT_FORMAT), variables);
    }
}
