package dev.sugawa.discordnotify.discord.gateway;

import java.time.Duration;

/** The wait before reconnecting. Doubles after each failure, and resets after a stable connection. */
final class Backoff {
    private final GatewayTimings timings;
    private Duration next;

    /** Starts with the shortest wait. */
    Backoff(GatewayTimings timings) {
        this.timings = timings;
        this.next = timings.firstRetry();
    }

    /** The next wait. connectedFor is how long the lost connection was usable. */
    Duration next(Duration connectedFor) {
        if (connectedFor.compareTo(timings.stable()) >= 0) {
            next = timings.firstRetry();
        }
        Duration delay = next;
        Duration doubled = delay.multipliedBy(2);
        next = doubled.compareTo(timings.maxRetry()) < 0 ? doubled : timings.maxRetry();
        return delay;
    }
}
