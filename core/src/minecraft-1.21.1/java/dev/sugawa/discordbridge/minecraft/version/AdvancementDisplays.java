package dev.sugawa.discordbridge.minecraft.version;

import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;

/** 進捗の表示の読み取り. */
public final class AdvancementDisplays {
    private AdvancementDisplays() {}

    /** 題名. */
    public static Component title(DisplayInfo display) {
        return display.getTitle();
    }

    /** 達成をチャットに出す進捗か. */
    public static boolean announcesToChat(DisplayInfo display) {
        return display.shouldAnnounceChat();
    }
}
