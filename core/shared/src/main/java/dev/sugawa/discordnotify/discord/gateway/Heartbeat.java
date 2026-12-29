package dev.sugawa.discordnotify.discord.gateway;

import java.time.Duration;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

/** Regular heartbeats. Reports if no ACK came before the next one. */
final class Heartbeat {
    private final GatewayThread thread;
    private final Runnable send;
    private final Runnable onMissingAck;
    private Future<?> timer;
    private boolean waitingForAck;

    /** send sends a heartbeat. */
    Heartbeat(GatewayThread thread, Runnable send, Runnable onMissingAck) {
        this.thread = thread;
        this.send = send;
        this.onMissingAck = onMissingAck;
    }

    /** Waits a random part of the interval first, then sends once per interval. */
    void start(Duration interval) {
        stop();
        waitingForAck = false;
        Duration firstDelay = Duration.ofMillis(
                (long) (interval.toMillis() * ThreadLocalRandom.current().nextDouble()));
        timer = thread.repeat(this::beat, firstDelay, interval);
    }

    /** An ACK arrived. */
    void acknowledge() {
        waitingForAck = false;
    }

    /** Stops sending. */
    void stop() {
        if (timer != null) {
            timer.cancel(false);
        }
    }

    private void beat() {
        if (waitingForAck) {
            onMissingAck.run();
            return;
        }
        waitingForAck = true;
        send.run();
    }
}
