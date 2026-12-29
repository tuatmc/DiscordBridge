package dev.sugawa.discordnotify.minecraft;

import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;

/** The start and the end of the server, as the mixins find them. */
public final class ServerLifecycle {
    private static Consumer<MinecraftServer> startListener = server -> {};
    private static Runnable stopListener = () -> {};

    private ServerLifecycle() {}

    /** Sets what happens at the start and at the end. */
    public static void listen(Consumer<MinecraftServer> onStart, Runnable onStop) {
        startListener = onStart;
        stopListener = onStop;
    }

    /** The server has started. */
    public static void start(MinecraftServer server) {
        startListener.accept(server);
    }

    /** The server is stopping, also after a crash. */
    public static void stop() {
        stopListener.run();
    }
}
