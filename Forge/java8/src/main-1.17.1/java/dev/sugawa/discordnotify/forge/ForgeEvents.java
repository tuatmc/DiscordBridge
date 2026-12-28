package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import dev.sugawa.discordnotify.minecraft.ServerLifecycle;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/** Passes the events to the MinecraftBridge. */
final class ForgeEvents {
    private static final IEventBus BUS = MinecraftForge.EVENT_BUS;

    private ForgeEvents() {}

    /** Registers all events. */
    static void register(MinecraftBridge bridge) {
        BUS.addListener((RegisterCommandsEvent event) -> bridge.registerCommands(event.getDispatcher()));
        ServerLifecycle.listen(server -> start(bridge, server), bridge::onServerStopping);
        registerPlayers(bridge);
        registerMessages(bridge);
    }

    private static void start(MinecraftBridge bridge, MinecraftServer server) {
        bridge.onServerStarting(server);
        bridge.onServerStarted();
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
        BUS.addListener((AdvancementEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onAdvancement(player, event.getAdvancement().getDisplay());
            }
        });
    }

    /** They come last, after other mods could cancel or change them. */
    private static void registerMessages(MinecraftBridge bridge) {
        BUS.addListener(
                EventPriority.LOWEST,
                false,
                (ServerChatEvent event) -> bridge.onChat(event.getPlayer(), event.getComponent(), event.getMessage()));
        BUS.addListener(EventPriority.LOWEST, false, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                bridge.onDeath(player);
            }
        });
    }
}
