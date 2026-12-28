package dev.sugawa.discordnotify.minecraft;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

/** Finds the message in a line of the chat, which also has the name of the player. */
final class ChatMessage {
    private static final String LINE_KEY = "chat.type.text";

    private ChatMessage() {}

    /** The message as other mods left it, or what the player typed if a mod gave the line another form. */
    static ITextComponent in(ITextComponent line, String typed) {
        if (line instanceof TextComponentTranslation) {
            TextComponentTranslation translation = (TextComponentTranslation) line;
            Object[] arguments = translation.getFormatArgs();
            if (translation.getKey().equals(LINE_KEY) && arguments.length == 2) {
                return toComponent(arguments[1]);
            }
        }
        return new TextComponentString(typed);
    }

    private static ITextComponent toComponent(Object argument) {
        return argument instanceof ITextComponent
                ? (ITextComponent) argument
                : new TextComponentString(String.valueOf(argument));
    }
}
