package dev.sugawa.discordnotify.forge;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.network.NetworkConstants;

/** Otherwise the list of servers shows them a red cross. Forge before 41.0.15 does not read it from mods.toml. */
@Mod.EventBusSubscriber(modid = "discordnotify", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PlayersWithoutMod {
    private PlayersWithoutMod() {}

    /** Accepts them. */
    @SubscribeEvent
    public static void accept(FMLConstructModEvent event) {
        ModLoadingContext.get()
                .registerExtensionPoint(
                        IExtensionPoint.DisplayTest.class,
                        () -> new IExtensionPoint.DisplayTest(
                                () -> NetworkConstants.IGNORESERVERONLY, (version, isServer) -> true));
    }
}
