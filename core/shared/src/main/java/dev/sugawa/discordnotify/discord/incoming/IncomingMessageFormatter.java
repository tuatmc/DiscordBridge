package dev.sugawa.discordnotify.discord.incoming;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.config.ConfigValues;
import dev.sugawa.discordnotify.discord.gateway.DiscordNames;
import dev.sugawa.discordnotify.text.Placeholders;
import dev.sugawa.discordnotify.util.Immutable;
import dev.sugawa.discordnotify.util.Texts;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Turns a Discord message into a line for the Minecraft chat. */
public final class IncomingMessageFormatter {
    private static final Set<Integer> ACCEPTED_TYPES = Immutable.set(0, 19);
    private static final int MESSAGE_LIMIT = 256;

    private IncomingMessageFormatter() {}

    /** Empty if the message is not to be sent. All checks are here: channel, bots, own messages, type, and whether the chat is enabled. */
    public static Optional<ChatLine> format(
            JsonObject message, String selfUserId, DiscordNames names, ConfigValues config) {
        Optional<JsonObject> author = JsonFields.object(message, "author");
        if (!author.isPresent() || !shouldSend(message, author.get(), selfUserId, config)) {
            return Optional.empty();
        }
        String body = body(message, names);
        List<ChatLine.Attachment> attachments = Attachments.parse(message);
        if (Texts.isBlank(body) && attachments.isEmpty()) {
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
        Map<String, String> variables = Immutable.map("displayName", displayName, "message", body);
        return Placeholders.expand(config.get(ConfigItems.DISCORD_CHAT_FORMAT), variables);
    }
}
