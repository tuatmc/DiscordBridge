package dev.sugawa.discordbridge.forge.version;

import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/** ForgeのイベントをMinecraftBridgeに流す. */
public final class ForgeEvents {
    private static final IEventBus BUS = MinecraftForge.EVENT_BUS;

    private ForgeEvents() {}

    /** 全てのイベントを登録する. */
    public static void register(MinecraftBridge bridge) {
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
