package dev.sugawa.discordnotify.discord.rest;

import dev.sugawa.discordnotify.net.HttpCall;
import dev.sugawa.discordnotify.net.Transport;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.time.Duration;

/** Sends a request once. A failed connection is a reply too. */
final class DiscordClient {
    private final Transport transport;
    private final Duration timeout;

    /** timeout covers everything until the body is read. */
    DiscordClient(Transport transport, Duration timeout) {
        this.transport = transport;
        this.timeout = timeout;
    }

    /** Sends once. */
    DiscordReply send(HttpCall request) throws InterruptedException {
        try {
            return DiscordReply.of(transport.exchange(request, timeout));
        } catch (SocketTimeoutException e) {
            return DiscordReply.unreachable("no response within " + timeout.getSeconds() + " seconds");
        } catch (IOException e) {
            return DiscordReply.unreachable(e.toString());
        }
    }
}
