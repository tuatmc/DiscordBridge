package dev.sugawa.discordbridge.forge.version;

import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;

/** ForgeのイベントをMinecraftBridgeに流す. */
public final class ForgeEvents {
    private ForgeEvents() {}

    /** 全てのイベントを登録する. */
    public static void register(MinecraftBridge bridge) {
        RegisterCommandsEvent.BUS.addListener(event -> bridge.registerCommands(event.getDispatcher()));
        registerLifecycle(bridge);
        registerPlayers(bridge);
        registerCancellable(bridge);
    }

    /** クラッシュのときは ServerStoppingEvent が来ないので, ServerStoppedEvent でも止める. */
    private static void registerLifecycle(MinecraftBridge bridge) {
        ServerStartingEvent.BUS.addListener(event -> bridge.onServerStarting(event.getServer()));
        ServerStartedEvent.BUS.addListener(event -> bridge.onServerStarted());
        ServerStoppingEvent.BUS.addListener(event -> bridge.onServerStopping());
        ServerStoppedEvent.BUS.addListener(event -> bridge.onServerStopping());
    }

    private static void registerPlayers(MinecraftBridge bridge) {
        PlayerLoggedInEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onPlayerJoin(player);
            }
        });
        PlayerLoggedOutEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onPlayerLeave(player);
            }
        });
        AdvancementEarnEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onAdvancement(player, event.getAdvancement());
            }
        });
    }

    /**
     * 監視用のリスナーで, ほかのModが取り消したり書き換えたりした後に受け取る.
     * EventBus 7.0.6以前は, 普通のリスナーが無いと監視用のリスナーを呼ばないので, 何もしないリスナーも足す.
     */
    private static void registerCancellable(MinecraftBridge bridge) {
        ServerChatEvent.BUS.addListener(event -> {});
        LivingDeathEvent.BUS.addListener(event -> {});
        ServerChatEvent.BUS.addListener((event, cancelled) -> {
            if (!cancelled) {
                bridge.onChat(event.getPlayer(), event.getMessage());
            }
        });
        LivingDeathEvent.BUS.addListener((event, cancelled) -> {
            if (!cancelled && event.getEntity() instanceof ServerPlayer player) {
                bridge.onDeath(player);
            }
        });
    }
}
