package dev.sugawa.discordnotify.forge;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;

/** Passes the events to the MinecraftBridge. Chat and deaths come last, after other mods could change or cancel them. */
public final class ForgeEvents {
    private final MinecraftBridge bridge;

    private ForgeEvents(MinecraftBridge bridge) {
        this.bridge = bridge;
    }

    /** Registers all events. */
    static void register(MinecraftBridge bridge) {
        MinecraftForge.EVENT_BUS.register(new ForgeEvents(bridge));
        AdvancementEvents.register(bridge);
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

    /** A chat message. Another mod can remove the whole line. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onChat(ServerChatEvent event) {
        if (event.getComponent() != null) {
            bridge.onChat(event.getPlayer(), messageIn(event));
        }
    }

    /**
     * Only the text of the usual line, which also has the name of the player.
     * The whole line if another mod changed its form or appended text.
     */
    private static ITextComponent messageIn(ServerChatEvent event) {
        ITextComponent line = event.getComponent();
        return line instanceof TextComponentTranslation && isUsual((TextComponentTranslation) line)
                ? toComponent(((TextComponentTranslation) line).getFormatArgs()[1])
                : line;
    }

    private static boolean isUsual(TextComponentTranslation line) {
        return line.getKey().equals("chat.type.text")
                && line.getFormatArgs().length == 2
                && line.getSiblings().isEmpty();
    }

    /** Another mod can put plain text into the line. */
    private static ITextComponent toComponent(Object part) {
        return part instanceof ITextComponent ? (ITextComponent) part : new TextComponentString(String.valueOf(part));
    }

    /** A death. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            bridge.onDeath((EntityPlayerMP) event.getEntityLiving());
        }
    }
}
