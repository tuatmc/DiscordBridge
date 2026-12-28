package dev.sugawa.discordnotify.minecraft;

import java.util.Arrays;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

/** Messages of commands, which the game sends in the name of the player like chat. */
public final class CommandMessages {
    private static final List<String> KEYS = Arrays.asList("chat.type.emote", "chat.type.announcement");

    private CommandMessages() {}

    /** Did /me or /say send it? */
    public static boolean contains(Component message) {
        return message instanceof TranslatableComponent && KEYS.contains(((TranslatableComponent) message).getKey());
    }
}
