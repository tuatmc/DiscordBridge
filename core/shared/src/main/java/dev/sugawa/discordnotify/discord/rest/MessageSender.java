package dev.sugawa.discordnotify.discord.rest;

import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.util.Immutable;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Sends to Discord, one by one and in order on its own thread. No method waits for the network. */
public final class MessageSender {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");
    private static final String THREAD_NAME = "DiscordNotify-Sender";
    private static final List<Duration> RETRY_DELAYS =
            Immutable.list(Duration.ofSeconds(1), Duration.ofSeconds(2), Duration.ofSeconds(4));
    private static final Duration REPLY_TIMEOUT = Duration.ofSeconds(15);

    private final PendingMessages pending = new PendingMessages();
    private final MessageDelivery delivery;
    private boolean started;

    /** apiBase is the URL of the Discord API without a slash at the end. */
    public MessageSender(Transport transport, String userAgent, URI apiBase) {
        this(transport, userAgent, apiBase, RETRY_DELAYS, REPLY_TIMEOUT);
    }

    /** Uses other waits after failures and another timeout. */
    MessageSender(
            Transport transport, String userAgent, URI apiBase, List<Duration> retryDelays, Duration replyTimeout) {
        this.delivery = new MessageDelivery(
                new DiscordClient(transport, replyTimeout), new MessageRequests(userAgent, apiBase), retryDelays);
    }

    /** Starts to send. The second call does nothing. */
    public synchronized void start() {
        if (!started) {
            started = true;
            startThread(this::deliverPending);
        }
    }

    /** Queues a message. Drops the oldest if there are too many, and this one after stopping. */
    public void enqueue(OutgoingMessage message) {
        if (pending.add(message)) {
            LOGGER.warn("Too many messages are waiting to be sent to Discord; dropped the oldest one");
        }
    }

    /** Drops waiting messages and stops. */
    public void stop() {
        close();
    }

    /** Drops waiting messages, sends this one at once and stops. Does nothing after stopping. */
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

    /** Logs only the type of unexpected exceptions, because their messages can contain the token. */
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
        Thread.sleep(duration.toMillis());
        return true;
    }

    private static void startThread(Runnable task) {
        Thread thread = new Thread(task, THREAD_NAME);
        thread.setDaemon(true);
        thread.start();
    }
}
