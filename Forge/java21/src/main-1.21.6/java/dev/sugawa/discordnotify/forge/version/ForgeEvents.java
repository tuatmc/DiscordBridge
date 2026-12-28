package dev.sugawa.discordnotify.forge.version;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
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

/** Passes the events to the MinecraftBridge. */
public final class ForgeEvents {
    private ForgeEvents() {}

    /** Registers all events. */
    public static void register(MinecraftBridge bridge) {
        RegisterCommandsEvent.BUS.addListener(event -> bridge.registerCommands(event.getDispatcher()));
        registerLifecycle(bridge);
        registerPlayers(bridge);
        registerCancellable(bridge);
    }

    /** After a crash there is no ServerStoppingEvent, so ServerStoppedEvent stops the bridge too. */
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
     * Monitors run last, after other mods cancelled or changed the event.
     * EventBus until 7.0.6 calls them only if there is a normal listener, so this adds one that does nothing.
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
