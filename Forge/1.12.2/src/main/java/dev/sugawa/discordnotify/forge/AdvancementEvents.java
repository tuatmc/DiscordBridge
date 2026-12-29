package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Passes the announced advancements to the MinecraftBridge. */
public final class AdvancementEvents {
    private final MinecraftBridge bridge;

    private AdvancementEvents(MinecraftBridge bridge) {
        this.bridge = bridge;
    }

    /** Registers the event. */
    static void register(MinecraftBridge bridge) {
        MinecraftForge.EVENT_BUS.register(new AdvancementEvents(bridge));
    }

    /** A player earned an advancement. */
    @SubscribeEvent
    public void onAdvancement(AdvancementEvent event) {
        DisplayInfo display = event.getAdvancement().getDisplay();
        if (display != null && display.shouldAnnounceToChat() && event.getEntityPlayer() instanceof EntityPlayerMP) {
            bridge.onAdvancement((EntityPlayerMP) event.getEntityPlayer(), display.getTitle());
        }
    }
}
