package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.stats.Achievement;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AchievementEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Passes the new achievements to the MinecraftBridge. The mappings of this module have no names for achievements. */
public final class AdvancementEvents {
    private final MinecraftBridge bridge;

    private AdvancementEvents(MinecraftBridge bridge) {
        this.bridge = bridge;
    }

    /** Registers the event. */
    static void register(MinecraftBridge bridge) {
        MinecraftForge.EVENT_BUS.register(new AdvancementEvents(bridge));
    }

    /** A player did what an achievement asks for, perhaps again. Comes last, after other mods could cancel it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAchievement(AchievementEvent event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
            if (isUnlockedNow(player, event.getAchievement())) {
                bridge.onAdvancement(player, event.getAchievement().getStatName());
            }
        }
    }

    /** The game ignores an achievement that the player has already, or whose parent is missing. */
    private static boolean isUnlockedNow(EntityPlayerMP player, Achievement achievement) {
        Achievement parent = achievement.field_75992_c;
        return !hasAchievement(player, achievement) && (parent == null || hasAchievement(player, parent));
    }

    private static boolean hasAchievement(EntityPlayerMP player, Achievement achievement) {
        return player.func_189102_a(achievement);
    }
}
