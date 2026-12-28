package dev.sugawa.discordnotify.minecraft;

import java.util.function.BiConsumer;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Connects two mixins. One knows the player at the start of a call, the other one sees the result deeper in the same
 * call. Used only on the server thread.
 */
public final class PlayerAction<T> {
    /** The game broadcasts a chat message of a player. */
    public static final PlayerAction<Component> CHAT = new PlayerAction<>();

    /** The game rewards a player for an advancement. */
    public static final PlayerAction<DisplayInfo> ADVANCEMENT = new PlayerAction<>();

    private BiConsumer<ServerPlayer, T> listener = (player, result) -> {};
    private ServerPlayer player;

    private PlayerAction() {}

    /** Passes the player and the result of each action to the listener. */
    public void listen(BiConsumer<ServerPlayer, T> listener) {
        this.listener = listener;
    }

    /** The call for the player starts. */
    public void start(ServerPlayer player) {
        this.player = player;
    }

    /** The call returns. */
    public void end() {
        player = null;
    }

    /** The result appears. Ignored outside of a call, and after the first result of a call. */
    public void complete(T result) {
        ServerPlayer actor = player;
        end();
        if (actor != null) {
            report(actor, result);
        }
    }

    /** A mixin knows both the player and the result. */
    public void report(ServerPlayer player, T result) {
        listener.accept(player, result);
    }
}
