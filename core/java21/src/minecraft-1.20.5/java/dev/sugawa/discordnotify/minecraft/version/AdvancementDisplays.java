package dev.sugawa.discordnotify.minecraft.version;

import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/** Reads how an advancement is displayed. */
public final class AdvancementDisplays {
    private AdvancementDisplays() {}

    /** The title. */
    public static Component title(DisplayInfo display, MinecraftServer server) {
        return display.getTitle();
    }

    /** Is it announced in the chat? */
    public static boolean announcesToChat(DisplayInfo display, MinecraftServer server) {
        return display.shouldAnnounceChat();
    }
}
