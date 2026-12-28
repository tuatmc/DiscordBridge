package dev.sugawa.discordnotify;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Keeps failures of the mod away from Minecraft. */
public final class EventGuard {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private EventGuard() {}

    /** Runs a task. Logs "Failed to {action}" if it throws, also if the loader API could not be linked. */
    public static void run(String action, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.error("Failed to {}", action, e);
        }
    }
}
