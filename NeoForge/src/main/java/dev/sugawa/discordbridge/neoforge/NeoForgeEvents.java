package dev.sugawa.discordbridge.neoforge;

import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

/** NeoForgeのイベントをMinecraftBridgeに流す. */
final class NeoForgeEvents {
    private static final IEventBus BUS = NeoForge.EVENT_BUS;

    private NeoForgeEvents() {}

    /** 全てのイベントを登録する. */
    static void register(MinecraftBridge bridge) {
        BUS.addListener((RegisterCommandsEvent event) -> bridge.registerCommands(event.getDispatcher()));
        registerLifecycle(bridge);
        registerPlayers(bridge);
        registerCancellable(bridge);
    }

    /** クラッシュのときは ServerStoppingEvent が来ないので, ServerStoppedEvent でも止める. */
    private static void registerLifecycle(MinecraftBridge bridge) {
        BUS.addListener((ServerStartingEvent event) -> bridge.onServerStarting(event.getServer()));
        BUS.addListener((ServerStartedEvent event) -> bridge.onServerStarted());
        BUS.addListener((ServerStoppingEvent event) -> bridge.onServerStopping());
        BUS.addListener((ServerStoppedEvent event) -> bridge.onServerStopping());
    }

    private static void registerPlayers(MinecraftBridge bridge) {
        BUS.addListener((PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onPlayerJoin(player);
            }
        });
        BUS.addListener((PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onPlayerLeave(player);
            }
        });
        BUS.addListener((AdvancementEarnEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onAdvancement(player, event.getAdvancement());
            }
        });
    }

    /** ほかのModが取り消したり書き換えたりした後に受け取る. */
    private static void registerCancellable(MinecraftBridge bridge) {
        BUS.addListener(
                EventPriority.LOWEST,
                false,
                (ServerChatEvent event) -> bridge.onChat(event.getPlayer(), event.getMessage()));
        BUS.addListener(EventPriority.LOWEST, false, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onDeath(player);
            }
        });
    }
}
