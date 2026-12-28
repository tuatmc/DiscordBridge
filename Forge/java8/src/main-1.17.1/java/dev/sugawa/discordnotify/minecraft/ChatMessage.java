package dev.sugawa.discordnotify.minecraft;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/** Finds the message in a line of the chat, which also has the name of the player. */
final class ChatMessage {
    private static final String LINE_KEY = "chat.type.text";

    private ChatMessage() {}

    /** The message as other mods left it. If one gave the line another form, the whole line, because it may be censored. */
    static Component in(Component line) {
        if (line instanceof TranslatableComponent translation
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
