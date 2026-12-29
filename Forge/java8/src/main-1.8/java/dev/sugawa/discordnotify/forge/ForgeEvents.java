package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AchievementEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Passes the events to the MinecraftBridge. They come last, after other mods could change or cancel them. */
public final class ForgeEvents {
    private final MinecraftBridge bridge;

    private ForgeEvents(MinecraftBridge bridge) {
        this.bridge = bridge;
    }

    /** Registers all events. */
    static void register(MinecraftBridge bridge) {
        MinecraftForge.EVENT_BUS.register(new ForgeEvents(bridge));
        FMLCommonHandler.instance().bus().register(new FmlEvents(bridge));
    }

    /** A chat message. Another mod can remove the whole line. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ServerChatEvent event) {
        if (event.component != null) {
            bridge.onChat(event.player, messageIn(event));
        }
    }

    /**
     * Only the text of the usual line, which also has the name of the player.
     * The whole line if another mod changed its form or appended text.
     */
    private static IChatComponent messageIn(ServerChatEvent event) {
        ChatComponentTranslation line = event.component;
        return isUsual(line) ? toComponent(line.getFormatArgs()[1]) : line;
    }

    private static boolean isUsual(ChatComponentTranslation line) {
        return line.getKey().equals("chat.type.text")
                && line.getFormatArgs().length == 2
                && line.getSiblings().isEmpty();
    }

    /** Another mod can put plain text into the line. */
    private static IChatComponent toComponent(Object part) {
        return part instanceof IChatComponent ? (IChatComponent) part : new ChatComponentText(String.valueOf(part));
    }

    /** An achievement, before the game looks whether the player can get it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAchievement(AchievementEvent event) {
        if (event.entityPlayer instanceof EntityPlayerMP) {
            bridge.onAdvancement((EntityPlayerMP) event.entityPlayer, event.achievement);
        }
    }

    /** A death. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP) {
            bridge.onDeath((EntityPlayerMP) event.entityLiving);
        }
    }
}
