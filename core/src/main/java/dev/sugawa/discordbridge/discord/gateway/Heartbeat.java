package dev.sugawa.discordbridge.discord.gateway;

import java.time.Duration;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

/** 定期的なheartbeat. 次に送るまでにACKが無ければ知らせる. */
final class Heartbeat {
    private final GatewayThread thread;
    private final Runnable send;
    private final Runnable onMissingAck;
    private Future<?> timer;
    private boolean waitingForAck;

    /** sendはheartbeatを送る処理. */
    Heartbeat(GatewayThread thread, Runnable send, Runnable onMissingAck) {
        this.thread = thread;
        this.send = send;
        this.onMissingAck = onMissingAck;
    }

    /** 最初だけ0から1倍の間隔を無作為に待ち, 以後は間隔ごとに送る. */
    void start(Duration interval) {
        stop();
        waitingForAck = false;
        Duration firstDelay = Duration.ofMillis(
                (long) (interval.toMillis() * ThreadLocalRandom.current().nextDouble()));
        timer = thread.repeat(this::beat, firstDelay, interval);
    }

    /** ACKを受けた. */
    void acknowledge() {
        waitingForAck = false;
    }

    /** 送るのをやめる. */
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
