package dev.sugawa.discordnotify.minecraft;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

/** Finds what Discord gets of a line of the chat. */
final class ChatMessage {
    private static final String LINE_KEY = "chat.type.text";

    private ChatMessage() {}

    /** The text of a usual line, without the name of the player. The whole line if a mod gave it another form. */
    static ITextComponent in(ITextComponent line) {
        if (line instanceof TextComponentTranslation && line.getSiblings().isEmpty()) {
            TextComponentTranslation translation = (TextComponentTranslation) line;
            Object[] arguments = translation.getFormatArgs();
            if (translation.getKey().equals(LINE_KEY) && arguments.length == 2) {
                return toComponent(arguments[1]);
            }
        }
        return line;
    }

    private static ITextComponent toComponent(Object argument) {
        return argument instanceof ITextComponent
                ? (ITextComponent) argument
                : new TextComponentString(String.valueOf(argument));
    }
}
