package dev.sugawa.discordnotify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordnotify.config.ConfigChange;
import dev.sugawa.discordnotify.config.ConfigException;
import dev.sugawa.discordnotify.config.ConfigItems;
import dev.sugawa.discordnotify.discord.gateway.FakeGateway;
import dev.sugawa.discordnotify.discord.gateway.FakeGatewayPeer;
import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.discord.rest.FakeDiscord;
import dev.sugawa.discordnotify.discord.rest.FakeDiscord.Request;
import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFormat;
import dev.sugawa.discordnotify.net.Transports;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(30)
class BridgeServiceTest {
    private static final PlayerInfo PLAYER = new PlayerInfo("steve", "Steve");

    private final FakeConfig config = new FakeConfig();
    private final BlockingQueue<String> minecraftChat = new LinkedBlockingQueue<>();
    private FakeDiscord discord;
    private FakeGateway gateway;
    private BridgeService service;

    @BeforeEach
    void create() throws IOException {
        discord = new FakeDiscord();
        gateway = new FakeGateway();
        discord.serveGateway(gateway.socketUrl(""));
        service = new BridgeService(
                Transports.create(), "1.2.3", config, languageCode -> Collections.emptyMap(), discord.apiBase());
    }

    @AfterEach
    void close() throws IOException {
        service.stop();
        gateway.close();
        discord.close();
    }

    @Test
    void relaysFromServerStartedUntilStop() throws Exception {
        service.start(new FakeMinecraft());
        assertNull(gateway.acceptWithin(100));
        service.serverStarted();
        FakeGatewayPeer peer = identified("token");
        assertEquals("server_start", discord.next().content());

        peer.event(
                "MESSAGE_CREATE",
                1,
                "{\"type\":0,\"channel_id\":\"123\",\"content\":\"hi\",\"author\":{\"id\":\"7\",\"username\":\"alice\"}}");
        assertEquals("<alice> hi", minecraftChat.poll(10, TimeUnit.SECONDS));

        service.stop();
        service.playerLeft(PLAYER);
        service.stop();
        assertEquals("server_stop", discord.next().content());
        assertEquals(1000, peer.readCloseCode());
        assertTrue(discord.staysQuiet());
    }

    @Test
    void sendsNothingWhenStoppedBeforeServerStarted() throws Exception {
        service.start(new FakeMinecraft());
        service.stop();
        assertTrue(discord.staysQuiet());
    }

    @Test
    void startsByReloadAfterFileIsFixed() throws Exception {
        config.broken = true;
        service.start(new FakeMinecraft());
        service.serverStarted();
        service.playerJoined(PLAYER);
        assertEquals(Optional.empty(), service.config());

        config.broken = false;
        service.reload();
        identified("token");
        assertEquals("botreload", discord.next().content());
        assertTrue(discord.staysQuiet());
    }

    @Test
    void keepsSettingsAndConnectionWhenFileIsBroken() throws Exception {
        startRunning();
        config.broken = true;
        assertThrows(ConfigException.class, service::reload);
        assertThrows(
                ConfigException.class,
                () -> service.update(Collections.singletonList(new ConfigChange<>(ConfigItems.BOT_TOKEN, "other"))));
        assertThrows(ConfigException.class, () -> service.remove(ConfigItems.BOT_TOKEN));

        service.playerJoined(PLAYER);
        Request request = discord.next();
        assertEquals("player_join", request.content());
        assertEquals("Bot token", request.authorization());
        assertNull(gateway.acceptWithin(100));
    }

    @Test
    void notifiesNewDestinationAfterChangeAndOldOneAfterRemoval() throws Exception {
        FakeGatewayPeer old = startRunning();
        service.update(Collections.singletonList(new ConfigChange<>(ConfigItems.BOT_TOKEN, "new")));
        assertEquals(1000, old.readCloseCode());
        FakeGatewayPeer current = identified("new");
        assertReloadedAt("new", "123");

        service.update(Collections.singletonList(new ConfigChange<>(ConfigItems.CHANNEL_ID, "456")));
        assertReloadedAt("new", "456");
        assertNull(gateway.acceptWithin(100));

        service.remove(ConfigItems.CHANNEL_ID);
        assertReloadedAt("new", "456");
        assertEquals(1000, current.readCloseCode());
        service.playerJoined(PLAYER);
        assertTrue(discord.staysQuiet());
    }

    @Test
    void keepsBothChangesOfTwoThreads() throws Exception {
        service.start(new FakeMinecraft());
        Thread rcon = new Thread(() -> service.commands().setMessage("death", false));
        config.duringUpdate = () -> startAndAwaitBlockedOrFinished(rcon);
        service.commands().setMessage("chat", false);
        rcon.join();
        for (String type : new String[] {"chat", "death"}) {
            assertFalse(service.config().get().get(ConfigItems.toggles().get(type)));
        }
    }

    private static void startAndAwaitBlockedOrFinished(Thread thread) {
        thread.start();
        while (thread.getState() != Thread.State.BLOCKED && thread.isAlive()) {
            Thread.yield();
        }
    }

    private FakeGatewayPeer startRunning() throws Exception {
        service.start(new FakeMinecraft());
        service.serverStarted();
        assertEquals("server_start", discord.next().content());
        return identified("token");
    }

    private FakeGatewayPeer identified(String token) throws Exception {
        FakeGatewayPeer peer = gateway.accept();
        peer.hello(600_000);
        assertEquals(token, peer.read().getAsJsonObject("d").get("token").getAsString());
        return peer;
    }

    private void assertReloadedAt(String token, String channelId) throws InterruptedException {
        Request request = discord.next();
        assertEquals("botreload", request.content());
        assertEquals("Bot " + token, request.authorization());
        assertEquals("/api/v10/channels/" + channelId + "/messages", request.path());
    }

    private final class FakeMinecraft implements MinecraftAccess {
        @Override
        public String version() {
            return "26.3";
        }

        @Override
        public Path serverDirectory() {
            return Paths.get("unused");
        }

        @Override
        public LanguageFormat languageFormat() {
            return new JsonFormat();
        }

        @Override
        public InputStream openEnglish() {
            return new ByteArrayInputStream(new byte[] {'{', '}'});
        }

        @Override
        public void broadcast(ChatLine line) {
            minecraftChat.add(line.text());
        }
    }
}
