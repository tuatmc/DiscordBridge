package dev.sugawa.discordnotify.minecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/** Chat messages, to which the game adds the name of the player. */
final class ChatMessages {
    private static final String KEY = "chat.type.text";

    private ChatMessages() {}

    /** The text without the name. All of it if another mod has replaced the message or added to it. */
    static Component textOf(Component message) {
        if (!(message instanceof TranslatableComponent)
                || !message.getSiblings().isEmpty()) {
            return message;
        }
        TranslatableComponent line = (TranslatableComponent) message;
        Object[] nameAndText = line.getArgs();
        return line.getKey().equals(KEY) && nameAndText.length == 2 ? toComponent(nameAndText[1]) : message;
    }

    private static Component toComponent(Object text) {
        return text instanceof Component ? (Component) text : new TextComponent(String.valueOf(text));
    }
}
