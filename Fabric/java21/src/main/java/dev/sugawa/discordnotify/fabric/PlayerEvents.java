package dev.sugawa.discordnotify.fabric;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** Events of the mixins, which some or all versions of Fabric API lack. */
public final class PlayerEvents {
    /** A player joined. */
    public static final Event<PlayerListener> JOIN = createPlayerEvent();

    /** A player leaves. */
    public static final Event<PlayerListener> LEAVE = createPlayerEvent();

    /** A player died. Comes before the CombatTracker is reset. */
    public static final Event<PlayerListener> DEATH = createPlayerEvent();

    /** A player earned an advancement. */
    public static final Event<AdvancementListener> ADVANCEMENT =
            EventFactory.createArrayBacked(AdvancementListener.class, listeners -> (player, advancement) -> {
                for (AdvancementListener listener : listeners) {
                    listener.onAdvancement(player, advancement);
                }
            });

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

    /** Receives earned advancements. */
    @FunctionalInterface
    public interface AdvancementListener {
        /** The player earned the advancement. */
        void onAdvancement(ServerPlayer player, AdvancementHolder advancement);
    }
}
