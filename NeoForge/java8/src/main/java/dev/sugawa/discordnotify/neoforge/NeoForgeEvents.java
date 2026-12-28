package dev.sugawa.discordnotify.neoforge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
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

/** Passes the events to the MinecraftBridge. */
final class NeoForgeEvents {
    private static final IEventBus BUS = NeoForge.EVENT_BUS;

    private NeoForgeEvents() {}

    /** Registers all events. */
    static void register(MinecraftBridge bridge) {
        BUS.addListener((RegisterCommandsEvent event) -> bridge.registerCommands(event.getDispatcher()));
        registerLifecycle(bridge);
        registerPlayers(bridge);
        registerCancellable(bridge);
    }

    /** After a crash there is no ServerStoppingEvent, so ServerStoppedEvent stops the bridge too. */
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
                event.getAdvancement().value().display().ifPresent(display -> bridge.onAdvancement(player, display));
            }
        });
    }

    /** Runs last, after other mods cancelled or changed the event. */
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
