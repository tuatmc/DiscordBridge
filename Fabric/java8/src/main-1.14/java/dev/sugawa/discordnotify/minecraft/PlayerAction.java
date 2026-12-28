package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.util.MarkedCall;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** What players do, as the mixins find it. */
public final class PlayerAction {
    /** The game broadcasts a chat message of a player. */
    public static final MarkedCall<ServerPlayer, Component> CHAT = new MarkedCall<>();

    /** The game rewards a player for an advancement. */
    public static final MarkedCall<ServerPlayer, DisplayInfo> ADVANCEMENT = new MarkedCall<>();

    private PlayerAction() {}
}
