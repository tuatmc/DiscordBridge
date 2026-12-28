package dev.sugawa.discordnotify.discord.rest;

import dev.sugawa.discordnotify.net.HttpCall;
import java.time.Duration;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Sends one message until it is delivered or given up. */
final class MessageDelivery {
    private static final Logger LOGGER = LogManager.getLogger("DiscordNotify");

    private final DiscordClient client;
    private final MessageRequests requests;
    private final List<Duration> retryDelays;

    /** retryDelays are the waits after failed connections and 5xx. Gives up after the last one. */
    MessageDelivery(DiscordClient client, MessageRequests requests, List<Duration> retryDelays) {
        this.client = client;
        this.requests = requests;
        this.retryDelays = retryDelays;
    }

    /** Sends a message. Retries reuse the request, so the nonce stays the same. */
    void deliver(OutgoingMessage message, RetryWait retryWait) throws InterruptedException {
        try {
            send(requests.create(message), retryWait);
        } catch (InvalidMessageException e) {
            LOGGER.error("Dropped a Discord message: {}", e.getMessage());
        }
    }

    private void send(HttpCall request, RetryWait retryWait) throws InterruptedException {
        int failures = 0;
        DiscordReply reply = client.send(request);
        while (reply.isRateLimited() || reply.isTemporaryFailure()) {
            if (reply.isTemporaryFailure() && failures == retryDelays.size()) {
                LOGGER.error("Dropped a Discord message after {} retries: {}", failures, reply.description());
                return;
            }
            Duration delay = reply.isRateLimited() ? reply.retryAfter() : retryDelays.get(failures++);
            if (!retryWait.await(delay)) {
                LOGGER.warn("Stopping; gave up resending a Discord message: {}", reply.description());
                return;
            }
            reply = client.send(request);
        }
        if (!reply.isSuccess()) {
            LOGGER.error("Dropped a message rejected by Discord: {}", reply.description());
        }
    }
}
