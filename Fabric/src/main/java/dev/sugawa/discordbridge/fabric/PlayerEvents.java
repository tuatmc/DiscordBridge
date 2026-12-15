package dev.sugawa.discordbridge.fabric;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** Fabric APIに無い, mixinが起こすイベント. 参加していない偽のプレイヤーでは起こさない. */
public final class PlayerEvents {
    /** 進捗の達成. */
    public static final Event<AdvancementListener> ADVANCEMENT =
            EventFactory.createArrayBacked(AdvancementListener.class, listeners -> (player, advancement) -> {
                for (AdvancementListener listener : listeners) {
                    listener.onAdvancement(player, advancement);
                }
            });

    /** 死亡. CombatTrackerが消える前に起こす. */
    public static final Event<DeathListener> DEATH =
            EventFactory.createArrayBacked(DeathListener.class, listeners -> player -> {
                for (DeathListener listener : listeners) {
                    listener.onDeath(player);
                }
            });

    private PlayerEvents() {}

    /** 進捗を達成したときに呼ぶ. 偽のプレイヤーが持ち主の進捗を進めたときは, 持ち主の達成とする. */
    public static void fireAdvancement(ServerPlayer player, AdvancementHolder advancement) {
        ServerPlayer online = findOnline(player);
        if (online != null) {
            ADVANCEMENT.invoker().onAdvancement(online, advancement);
        }
    }

    /** 死亡したときに呼ぶ. */
    public static void fireDeath(ServerPlayer player) {
        if (findOnline(player) == player) {
            DEATH.invoker().onDeath(player);
        }
    }

    private static ServerPlayer findOnline(ServerPlayer player) {
        return player.level().getServer().getPlayerList().getPlayer(player.getUUID());
    }

    /** 進捗の達成を受け取る. */
    @FunctionalInterface
    public interface AdvancementListener {
        /** 進捗を達成した. */
        void onAdvancement(ServerPlayer player, AdvancementHolder advancement);
    }

    /** 死亡を受け取る. */
    @FunctionalInterface
    public interface DeathListener {
        /** 死亡した. */
        void onDeath(ServerPlayer player);
    }
}
