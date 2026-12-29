package dev.sugawa.discordnotify.fabric;

import com.mojang.brigadier.CommandDispatcher;
import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;

/** Events of the server. */
public final class ServerEvents {
    /**
     * The game has registered its commands, at the start and at each reload. The event of Fabric API comes earlier, so
     * that the game would log a warning for each argument that catches unexpected input.
     */
    public static final Event<CommandListener> COMMANDS =
            EventFactory.createArrayBacked(CommandListener.class, listeners -> dispatcher -> {
                for (CommandListener listener : listeners) {
                    listener.onRegister(dispatcher);
                }
            });

    private ServerEvents() {}

    /** Registers the events of the server and the commands. */
    static void register(MinecraftBridge bridge) {
        COMMANDS.register(bridge::registerCommands);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> start(bridge, server));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> bridge.onServerStopping());
    }

    /** The oldest Fabric API has no event before the start. */
    private static void start(MinecraftBridge bridge, MinecraftServer server) {
        bridge.onServerStarting(server);
        bridge.onServerStarted();
    }

    /** Adds commands. */
    @FunctionalInterface
    public interface CommandListener {
        /** Commands can be added to the dispatcher. */
        void onRegister(CommandDispatcher<CommandSourceStack> dispatcher);
    }
}
