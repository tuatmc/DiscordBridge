package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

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
}
