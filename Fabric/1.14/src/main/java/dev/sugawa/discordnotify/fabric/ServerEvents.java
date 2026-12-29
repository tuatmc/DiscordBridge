package dev.sugawa.discordnotify.fabric;

import dev.sugawa.discordnotify.minecraft.MinecraftBridge;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.MinecraftServer;

/** Events of the mixins, which the Fabric API of the oldest versions lacks. */
public final class ServerEvents {
    /** The server starts. It keeps its commands until it stops, also after a reload. */
    public static final Event<ServerListener> STARTING = createServerEvent();

    /** The server has started. */
    public static final Event<ServerListener> STARTED = createServerEvent();

    /** The server stops, with the players still online. */
    public static final Event<ServerListener> STOPPING = createServerEvent();

    private ServerEvents() {}

    /** Registers the events of the server and the commands. */
    static void register(MinecraftBridge bridge) {
        STARTING.register(server -> bridge.registerCommands(server.getCommands().getDispatcher()));
        STARTING.register(bridge::onServerStarting);
        STARTED.register(server -> bridge.onServerStarted());
        STOPPING.register(server -> bridge.onServerStopping());
    }

    private static Event<ServerListener> createServerEvent() {
        return EventFactory.createArrayBacked(ServerListener.class, listeners -> server -> {
            for (ServerListener listener : listeners) {
                listener.onEvent(server);
            }
        });
    }

    /** Receives an event of the server. */
    @FunctionalInterface
    public interface ServerListener {
        /** Something happened to the server. */
        void onEvent(MinecraftServer server);
    }
}
