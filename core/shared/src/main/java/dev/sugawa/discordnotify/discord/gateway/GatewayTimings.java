package dev.sugawa.discordnotify.discord.gateway;

import java.time.Duration;

/** Durations of the connection. */
final class GatewayTimings {
    /** The normal timings. No pattern of failures can reach the limit of 1000 Identify per day. */
    static final GatewayTimings STANDARD = new GatewayTimings(
            Duration.ofSeconds(1), Duration.ofMinutes(2), Duration.ofMinutes(10), Duration.ofSeconds(30));

    private final Duration firstRetry;
    private final Duration maxRetry;
    private final Duration stable;
    private final Duration openTimeout;

    /** Takes the durations in the order of the methods. */
    GatewayTimings(Duration firstRetry, Duration maxRetry, Duration stable, Duration openTimeout) {
        this.firstRetry = firstRetry;
        this.maxRetry = maxRetry;
        this.stable = stable;
        this.openTimeout = openTimeout;
    }

    /** The shortest wait before reconnecting. */
    Duration firstRetry() {
        return firstRetry;
    }

    /** The longest wait before reconnecting. */
    Duration maxRetry() {
        return maxRetry;
    }

    /** How long a connection has to last to reset the wait. */
    Duration stable() {
        return stable;
    }

    /** The limit from starting to connect until Hello. */
    Duration openTimeout() {
        return openTimeout;
    }
}
