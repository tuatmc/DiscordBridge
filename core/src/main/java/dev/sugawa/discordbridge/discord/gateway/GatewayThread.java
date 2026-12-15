package dev.sugawa.discordbridge.discord.gateway;

import java.time.Duration;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Gatewayの処理を全て順番に行うデーモンスレッド. 最初に使うときに始まる. */
final class GatewayThread {
    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayThread.class);

    private final ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(1, GatewayThread::create);

    /** まだスレッドは始めない. */
    GatewayThread() {
        executor.setRemoveOnCancelPolicy(true);
    }

    /** 渡した順に行う. */
    void run(Runnable task) {
        executor.execute(logged(task));
    }

    /** 待ってから1回行う. */
    Future<?> schedule(Runnable task, Duration delay) {
        return executor.schedule(logged(task), delay.toMillis(), TimeUnit.MILLISECONDS);
    }

    /** 取り消すまで繰り返す. */
    Future<?> repeat(Runnable task, Duration firstDelay, Duration interval) {
        return executor.scheduleWithFixedDelay(
                logged(task), firstDelay.toMillis(), interval.toMillis(), TimeUnit.MILLISECONDS);
    }

    private static Thread create(Runnable task) {
        Thread thread = new Thread(task, "DiscordBridge-Gateway");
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
