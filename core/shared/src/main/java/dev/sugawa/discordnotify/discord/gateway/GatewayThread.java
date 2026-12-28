package dev.sugawa.discordnotify.discord.gateway;

import java.time.Duration;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The daemon thread that does all gateway work in order. Starts when it is first used. */
final class GatewayThread {
    private static final Logger LOGGER = LogManager.getLogger(GatewayThread.class);

    private final ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(1, GatewayThread::create);

    /** Does not start the thread yet. */
    GatewayThread() {
        executor.setRemoveOnCancelPolicy(true);
    }

    /** Runs tasks in the given order. */
    void run(Runnable task) {
        executor.execute(logged(task));
    }

    /** Runs once after a delay. */
    Future<?> schedule(Runnable task, Duration delay) {
        return executor.schedule(logged(task), delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** Repeats until cancelled. */
    Future<?> repeat(Runnable task, Duration firstDelay, Duration interval) {
        return executor.scheduleWithFixedDelay(
                logged(task), firstDelay.toMillis(), interval.toMillis(), TimeUnit.MILLISECONDS);
    }

    private static Thread create(Runnable task) {
        Thread thread = new Thread(task, "DiscordNotify-Gateway");
        thread.setDaemon(true);
        return thread;
    }

    private static Runnable logged(Runnable task) {
        return () -> {
            try {
                task.run();
            } catch (Throwable error) {
                LOGGER.error("Unexpected error in the Discord connection", error);
            }
        };
    }
}
