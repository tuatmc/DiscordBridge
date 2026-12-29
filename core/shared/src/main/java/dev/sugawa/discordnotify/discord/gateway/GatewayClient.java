package dev.sugawa.discordnotify.discord.gateway;

import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.util.Texts;
import java.net.URI;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The connection to the Discord gateway. Safe to use from any thread, and never blocks. */
public final class GatewayClient {
    private static final Logger LOGGER = LogManager.getLogger(GatewayClient.class);
    private static final DiscordNames NO_NAMES = new NameTable();

    private final Transport transport;
    private final GatewayListener listener;
    private final GatewayTimings timings;
    private final GatewayAddress address;
    private final GatewayThread thread = new GatewayThread();
    private volatile GatewaySession session;

    /** apiBase is the URL of the Discord API. Does not connect yet. */
    public GatewayClient(Transport transport, String userAgent, URI apiBase, GatewayListener listener) {
        this(transport, userAgent, apiBase, listener, GatewayTimings.STANDARD);
    }

    /** Uses other timings. */
    GatewayClient(
            Transport transport, String userAgent, URI apiBase, GatewayListener listener, GatewayTimings timings) {
        this.transport = transport;
        this.listener = listener;
        this.timings = timings;
        this.address = new GatewayAddress(transport, userAgent, apiBase, timings.openTimeout());
    }

    /** Does nothing if this token is connected or reconnecting. Otherwise closes and connects again. */
    public synchronized void connect(String botToken) {
        String token = Texts.strip(botToken);
        if (session != null && session.isActiveWith(token)) {
            return;
        }
        disconnect();
        if (token.isEmpty()) {
            LOGGER.error("Cannot connect to Discord because discord.bot_token is blank");
            return;
        }
        session = new GatewaySession(transport, address, thread, timings, listener, token);
        session.start();
    }

    /** Closes the connection, if there is one. */
    public synchronized void disconnect() {
        if (session != null) {
            session.end();
            session = null;
        }
    }

    /** Names of the current connection. Kept while reconnecting, empty after a new token or disconnect. */
    public DiscordNames names() {
        GatewaySession current = session;
        return current == null ? NO_NAMES : current.names();
    }
}
