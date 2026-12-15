package dev.sugawa.discordbridge.discord.rest;

import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1件を, 届くか諦めるまで送る. */
final class MessageDelivery {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final DiscordClient client;
    private final MessageRequests requests;
    private final List<Duration> retryDelays;

    /** retryDelays は通信の失敗と5xxの後に待つ時間. 尽きたら諦める. */
    MessageDelivery(DiscordClient client, MessageRequests requests, List<Duration> retryDelays) {
        this.client = client;
        this.requests = requests;
        this.retryDelays = retryDelays;
    }

    /** 送る. 送り直しには同じリクエストを使うので nonce も同じになる. */
    void deliver(OutgoingMessage message, RetryWait retryWait) throws InterruptedException {
        try {
            send(requests.create(message), retryWait);
        } catch (InvalidMessageException e) {
            LOGGER.error("Dropped a Discord message: {}", e.getMessage());
        }
    }

    private void send(HttpRequest request, RetryWait retryWait) throws InterruptedException {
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
