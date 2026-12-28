package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStartingEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppingEvent;

/** Passes the events to the MinecraftBridge. Public, because Forge calls the methods from a class of its own. */
public final class ForgeEvents {
    private final MinecraftBridge bridge;

    /** Takes the receiver of the events. */
    ForgeEvents(MinecraftBridge bridge) {
        this.bridge = bridge;
    }

    /** Also comes for each /reload. */
    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent event) {
        bridge.registerCommands(event.getDispatcher());
    }

    /** The server is starting. */
    @SubscribeEvent
    public void onStarting(FMLServerStartingEvent event) {
        bridge.onServerStarting(event.getServer());
    }

    /** The server has started. */
    @SubscribeEvent
    public void onStarted(FMLServerStartedEvent event) {
        bridge.onServerStarted();
    }

    /** The server is stopping. */
    @SubscribeEvent
    public void onStopping(FMLServerStoppingEvent event) {
        bridge.onServerStopping();
    }

    /** After a crash, only this event comes. */
    @SubscribeEvent
    public void onStopped(FMLServerStoppedEvent event) {
        bridge.onServerStopping();
    }

    /** A player joined. */
    @SubscribeEvent
    public void onJoin(PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            bridge.onPlayerJoin((ServerPlayerEntity) event.getPlayer());
        }
    }

    /** A player left. */
    @SubscribeEvent
    public void onLeave(PlayerLoggedOutEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            bridge.onPlayerLeave((ServerPlayerEntity) event.getPlayer());
        }
    }

    /** A player earned an advancement. */
    @SubscribeEvent
    public void onAdvancement(AdvancementEvent event) {
        if (event.getEntity() instanceof ServerPlayerEntity) {
            bridge.onAdvancement(
                    (ServerPlayerEntity) event.getEntity(),
                    event.getAdvancement().getDisplay());
        }
    }

    /** Comes last, after other mods cancelled or changed the message. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ServerChatEvent event) {
        bridge.onChat(event.getPlayer(), event.getComponent(), event.getMessage());
    }

    /** Comes last, after other mods cancelled the death. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayerEntity) {
            bridge.onDeath((ServerPlayerEntity) event.getEntity());
        }
    }
}
