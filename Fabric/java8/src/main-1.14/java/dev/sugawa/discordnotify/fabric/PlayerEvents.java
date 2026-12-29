package dev.sugawa.discordnotify.fabric;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;

/** Events of the mixins, which the Fabric API of some or all versions lacks. */
public final class PlayerEvents {
    /** A player joined. */
    public static final Event<PlayerListener> JOIN = createPlayerEvent();

    /** A player leaves. */
    public static final Event<PlayerListener> LEAVE = createPlayerEvent();

    /** A player died. Comes before the CombatTracker is reset. */
    public static final Event<PlayerListener> DEATH = createPlayerEvent();

    private PlayerEvents() {}

    private static Event<PlayerListener> createPlayerEvent() {
        return EventFactory.createArrayBacked(PlayerListener.class, listeners -> player -> {
            for (PlayerListener listener : listeners) {
                listener.onEvent(player);
            }
        });
    }

    /** Receives an event of a player. */
    @FunctionalInterface
    public interface PlayerListener {
        /** Something happened to the player. */
        void onEvent(ServerPlayer player);
    }
}
