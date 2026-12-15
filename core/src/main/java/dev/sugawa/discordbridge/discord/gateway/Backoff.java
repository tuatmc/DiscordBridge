package dev.sugawa.discordbridge.discord.gateway;

import java.time.Duration;

/** 再接続の間隔. 失敗のたびに倍にし, 接続がしばらく続いた後は最短に戻す. */
final class Backoff {
    private final GatewayTimings timings;
    private Duration next;

    /** 最短の間隔から始める. */
    Backoff(GatewayTimings timings) {
        this.timings = timings;
        this.next = timings.firstRetry();
    }

    /** 次に待つ時間. connectedForは切れた接続が使えていた時間. */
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
