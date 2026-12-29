package dev.sugawa.discordnotify.forge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.entity.player.EntityPlayerMP;

/** Passes the events of the bus of FML to the MinecraftBridge. */
public final class FmlEvents {
    private final MinecraftBridge bridge;

    /** Takes the receiver. */
    FmlEvents(MinecraftBridge bridge) {
        this.bridge = bridge;
    }

    /** A player joined. */
    @SubscribeEvent
    public void onJoin(PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            bridge.onPlayerJoin((EntityPlayerMP) event.player);
        }
    }

    /** A player left. */
    @SubscribeEvent
    public void onLeave(PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            bridge.onPlayerLeave((EntityPlayerMP) event.player);
        }
    }

    /** The end of a tick. */
    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            bridge.onServerTick();
        }
    }
}
