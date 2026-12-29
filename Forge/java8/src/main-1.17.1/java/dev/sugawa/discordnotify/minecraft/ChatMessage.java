package dev.sugawa.discordnotify.minecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/** Finds what Discord gets of a line of the chat. */
final class ChatMessage {
    private static final String LINE_KEY = "chat.type.text";

    private ChatMessage() {}

    /** The text of a usual line, without the name of the player. The whole line if a mod gave it another form. */
    static Component in(Component line) {
        if (line instanceof TranslatableComponent translation
                && line.getSiblings().isEmpty()
                && translation.getKey().equals(LINE_KEY)
                && translation.getArgs().length == 2) {
            return toComponent(translation.getArgs()[1]);
        }
        return line;
    }

    private static Component toComponent(Object argument) {
        return argument instanceof Component component ? component : new TextComponent(String.valueOf(argument));
    }
}
