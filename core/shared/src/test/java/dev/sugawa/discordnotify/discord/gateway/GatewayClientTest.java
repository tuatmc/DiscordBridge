package dev.sugawa.discordnotify.discord.gateway;

import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonObject;
import dev.sugawa.discordnotify.net.Transports;
import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(value = 30, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class GatewayClientTest {
    private static final int NO_HEARTBEAT = 600_000;
    private static final GatewayTimings FAST = new GatewayTimings(
            Duration.ofMillis(5), Duration.ofMillis(20), Duration.ofMinutes(1), Duration.ofSeconds(20));

    private final BlockingQueue<String> received = new LinkedBlockingQueue<>();
    private FakeGateway discord;
    private GatewayClient client;

    @BeforeEach
    void start() throws IOException {
        discord = new FakeGateway();
        client = new GatewayClient(
                Transports.create(),
                "test",
                discord.apiBase(),
                (message, selfUserId) ->
                        received.add(selfUserId + ":" + message.get("content").getAsString()),
                FAST);
    }

    @AfterEach
    void stop() throws IOException {
        client.disconnect();
        discord.close();
    }

    @Test
    void resumesOnResumeUrlAfterDrop() throws Exception {
        client.connect(" token\n");
        FakeGatewayPeer first = discord.accept();
        assertEquals("/?v=10&encoding=json", first.path());
        first.hello(NO_HEARTBEAT);
        JsonObject identify = first.read();
        assertEquals(2, identify.get("op").getAsInt());
        assertEquals("token", identify.getAsJsonObject("d").get("token").getAsString());
        assertEquals(33281, identify.getAsJsonObject("d").get("intents").getAsInt());
        sendReady(first);
        first.event("MESSAGE_CREATE", 2, "{\"content\":\"hi\"}");
        assertEquals("9:hi", received.poll(10, TimeUnit.SECONDS));
        first.drop();

        FakeGatewayPeer second = discord.accept();
        assertEquals("/resume/?v=10&encoding=json", second.path());
        second.hello(NO_HEARTBEAT);
        assertEquals(
                FakeGateway.json("{\"op\":6,\"d\":{\"token\":\"token\",\"session_id\":\"abc\",\"seq\":2}}"),
                second.read());
    }

    @Test
    void identifiesAgainWhenSessionIsInvalid() throws Exception {
        client.connect("token");
        FakeGatewayPeer first = identified();
        sendReady(first);
        first.send("{\"op\":9,\"d\":false}");

        assertEquals("/?v=10&encoding=json", identified().path());
        assertEquals(1, discord.addressRequests());
    }

    @Test
    void stopsOnFatalCloseUntilConnectedAgain() throws Exception {
        client.connect("token");
        identified().close(4004);
        assertNull(discord.acceptWithin(200));

        client.connect("token");
        identified();
    }

    @Test
    void reconnectsWhenHeartbeatsAreNotAnswered() throws Exception {
        client.connect("token");
        FakeGatewayPeer silent = discord.accept();
        silent.hello(50);
        assertEquals(4000, silent.readCloseCode());
        identified();
    }

    @Test
    void changesTokenWithoutKeepingOldConnection() throws Exception {
        client.connect("old");
        FakeGatewayPeer old = identified();
        sendReady(old);
        old.sendInFragments(
                "{\"op\":0,\"t\":\"GUILD_CREATE\",\"s\":2,\"d\":{\"id\":\"1\",\"name\":\"" + repeat("長", 100_000)
                        + "\"}}",
                1000);
        old.event("MESSAGE_CREATE", 3, "{\"content\":\"hi\"}");
        assertEquals("9:hi", received.poll(10, TimeUnit.SECONDS));
        assertEquals(Optional.of(repeat("長", 100_000)), client.names().guild("1"));

        client.connect("old");
        client.connect("new");
        assertEquals(Optional.empty(), client.names().guild("1"));
        assertEquals(1000, old.readCloseCode());
        identified();
        assertNull(discord.acceptWithin(100));
    }

    private FakeGatewayPeer identified() throws Exception {
        FakeGatewayPeer peer = discord.accept();
        peer.hello(NO_HEARTBEAT);
        assertEquals(2, peer.read().get("op").getAsInt());
        return peer;
    }

    private void sendReady(FakeGatewayPeer peer) throws IOException {
        peer.event(
                "READY",
                1,
                "{\"session_id\":\"abc\",\"user\":{\"id\":\"9\"},\"guilds\":[{\"id\":\"1\",\"unavailable\":true}],"
                        + "\"resume_gateway_url\":\"" + discord.socketUrl("/resume") + "\"}");
    }
}
