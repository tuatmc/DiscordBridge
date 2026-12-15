package dev.sugawa.discordbridge.discord.gateway;

import java.net.URI;
import java.net.http.HttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** DiscordのGatewayへの接続. どのスレッドから使ってもよく, 待たせない. */
public final class GatewayClient {
    private static final Logger LOGGER = LoggerFactory.getLogger(GatewayClient.class);
    private static final DiscordNames NO_NAMES = new NameTable();

    private final HttpClient http;
    private final GatewayListener listener;
    private final GatewayTimings timings;
    private final GatewayAddress address;
    private final GatewayThread thread = new GatewayThread();
    private volatile GatewaySession session;

    /** apiBaseはDiscordのAPIのURL. まだ接続しない. */
    public GatewayClient(HttpClient http, URI apiBase, GatewayListener listener) {
        this(http, apiBase, listener, GatewayTimings.STANDARD);
    }

    /** 時間の設定を変える. */
    GatewayClient(HttpClient http, URI apiBase, GatewayListener listener, GatewayTimings timings) {
        this.http = http;
        this.listener = listener;
        this.timings = timings;
        this.address = new GatewayAddress(http, apiBase, timings.openTimeout());
    }

    /** 同じトークンで接続中か再接続中なら何もしない. 違えば閉じてつなぎ直す. */
    public synchronized void connect(String botToken) {
        String token = botToken.strip();
        if (session != null && session.isActiveWith(token)) {
            return;
        }
        disconnect();
        if (token.isEmpty()) {
            LOGGER.error("Cannot connect to Discord because discord.bot_token is blank");
            return;
        }
        session = new GatewaySession(http, address, thread, timings, listener, token);
        session.start();
    }

    /** 接続を閉じる. 接続していなければ何もしない. */
    public synchronized void disconnect() {
        if (session != null) {
            session.end();
            session = null;
        }
    }

    /** 今の接続の名前の表. 再接続中は前の表, トークンの変更か disconnect の後は空の表. */
    public DiscordNames names() {
        GatewaySession current = session;
        return current == null ? NO_NAMES : current.names();
    }
}
