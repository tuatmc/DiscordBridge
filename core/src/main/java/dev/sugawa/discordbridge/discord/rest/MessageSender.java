package dev.sugawa.discordbridge.discord.rest;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Discordへの送信. 専用のスレッドで順番を保って1件ずつ送る. どのメソッドも通信を待たない. */
public final class MessageSender {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final String THREAD_NAME = "DiscordBridge-Sender";
    private static final List<Duration> RETRY_DELAYS =
            List.of(Duration.ofSeconds(1), Duration.ofSeconds(2), Duration.ofSeconds(4));
    private static final Duration REPLY_TIMEOUT = Duration.ofSeconds(15);

    private final PendingMessages pending = new PendingMessages();
    private final MessageDelivery delivery;
    private boolean started;

    /** apiBase はDiscordのAPIのURL (末尾の / は無し). */
    public MessageSender(HttpClient http, URI apiBase) {
        this(http, apiBase, RETRY_DELAYS, REPLY_TIMEOUT);
    }

    /** 失敗の後に待つ時間と, 応答を待つ時間を変える. */
    MessageSender(HttpClient http, URI apiBase, List<Duration> retryDelays, Duration replyTimeout) {
        this.delivery =
                new MessageDelivery(new DiscordClient(http, replyTimeout), new MessageRequests(apiBase), retryDelays);
    }

    /** 送信を始める. 2回目は何もしない. */
    public synchronized void start() {
        if (!started) {
            started = true;
            startThread(this::deliverPending);
        }
    }

    /** 送信待ちに加える. あふれたら古いものを捨てる. 停止の後は捨てる. */
    public void enqueue(OutgoingMessage message) {
        if (pending.add(message)) {
            LOGGER.warn("Too many messages are waiting to be sent to Discord; dropped the oldest one");
        }
    }

    /** 送信待ちを捨てて終わる. */
    public void stop() {
        close();
    }

    /** 送信待ちを捨て, 列を通さずにすぐ送って終わる. 停止の後は何もしない. */
    public void stopWith(OutgoingMessage lastMessage) {
        if (close()) {
            startThread(() -> deliver(lastMessage, MessageSender::sleep));
        }
    }

    private boolean close() {
        Optional<Integer> discarded = pending.close();
        discarded
                .filter(count -> count > 0)
                .ifPresent(count -> LOGGER.warn("Stopping; discarded {} messages waiting to be sent", count));
        return discarded.isPresent();
    }

    private void deliverPending() {
        try {
            Optional<OutgoingMessage> message = pending.take();
            while (message.isPresent()) {
                deliver(message.get(), pending::waitUnlessClosed);
                message = pending.take();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** 例外の文にはトークンが入りうるので, 種類だけをログに出す. */
    private void deliver(OutgoingMessage message, RetryWait retryWait) {
        try {
            delivery.deliver(message, retryWait);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException | StackOverflowError e) {
            LOGGER.error(
                    "Dropped a Discord message: unexpected {}", e.getClass().getName());
        }
    }

    private static boolean sleep(Duration duration) throws InterruptedException {
        Thread.sleep(duration);
        return true;
    }

    private static void startThread(Runnable task) {
        Thread thread = new Thread(task, THREAD_NAME);
        thread.setDaemon(true);
        thread.start();
    }
}
