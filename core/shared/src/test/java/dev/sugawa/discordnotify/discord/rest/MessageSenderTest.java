package dev.sugawa.discordnotify.discord.rest;

import static dev.sugawa.discordnotify.testing.TestValues.repeat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.sugawa.discordnotify.discord.UserAgent;
import dev.sugawa.discordnotify.discord.rest.FakeDiscord.Reply;
import dev.sugawa.discordnotify.discord.rest.FakeDiscord.Request;
import dev.sugawa.discordnotify.net.HttpCall;
import dev.sugawa.discordnotify.net.Transport;
import dev.sugawa.discordnotify.net.Transports;
import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MessageSenderTest {
    private static final String USER_AGENT = UserAgent.of("1.2.3");
    private static final DiscordTarget TARGET = new DiscordTarget("secret", "123");
    private static final Reply LONG_LIMIT = new Reply(429, "60", "{}", 0);

    private final Transport transport = Transports.create();
    private FakeDiscord discord;
    private MessageSender sender;

    @AfterEach
    void close() {
        sender.stop();
        discord.close();
    }

    @Test
    void sendsInOrderWithRequiredHeaders() throws Exception {
        open(new Reply(200, null, "{}", 50));
        enqueue("1", "2", "3");
        Request first = discord.next();
        assertEquals("1", first.content());
        assertEquals("/api/v10/channels/123/messages", first.path());
        assertEquals("Bot secret", first.authorization());
        assertTrue(first.userAgent().matches("DiscordBot \\(https://\\S+, 1\\.2\\.3\\)"));
        assertEquals("2", discord.next().content());
        assertEquals("3", discord.next().content());
    }

    @Test
    void addsNonceWithoutBreakingOtherFields() throws Exception {
        open();
        String embeds = "[{\"title\":\"<&'\\u3042\",\"color\":12345678901234567890,\"url\":null}]";
        String json = "{\"nonce\":\"fixed\",\"embeds\":" + embeds + "}";
        sender.enqueue(new OutgoingMessage(TARGET, json));
        sender.enqueue(new OutgoingMessage(TARGET, json));
        Request first = discord.next();
        assertEquals(
                "[{\"title\":\"<&'\u3042\",\"color\":12345678901234567890,\"url\":null}]",
                first.body().get("embeds").toString());
        assertTrue(first.nonce().length() <= 25);
        assertTrue(first.body().get("enforce_nonce").getAsBoolean());
        assertNotEquals(first.nonce(), discord.next().nonce());
    }

    @Test
    void resendsSameMessageAfterRateLimit() throws Exception {
        open(new Reply(429, "0.3", "{}", 0), new Reply(429, null, "{\"retry_after\":0.01}", 0));
        enqueue("1", "2");
        Request first = discord.next();
        long start = System.nanoTime();
        Request second = discord.next();
        assertTrue(System.nanoTime() - start >= Duration.ofMillis(150).toNanos());
        assertSameRequest(first, second);
        assertSameRequest(first, discord.next());
        assertEquals("2", discord.next().content());
    }

    @Test
    void givesUpAfterThreeRetries() throws Exception {
        Reply down = Reply.status(503);
        open(down, down, down, down);
        enqueue("1", "2");
        Request first = discord.next();
        for (int retry = 0; retry < 3; retry++) {
            assertSameRequest(first, discord.next());
        }
        assertEquals("2", discord.next().content());
    }

    @Test
    void resendsWhenNoReplyArrives() throws Exception {
        open(new Reply(200, null, "{}", 2000));
        enqueue("1");
        assertSameRequest(discord.next(), discord.next());
    }

    @Test
    void dropsRejectedMessage() throws Exception {
        open(Reply.status(403));
        enqueue("1", "2");
        assertEquals("1", discord.next().content());
        assertEquals("2", discord.next().content());
    }

    @Test
    void survivesInvalidInput() throws Exception {
        open();
        for (String token : Arrays.asList("a\nb", "\uff41", "a b")) {
            sender.enqueue(new OutgoingMessage(new DiscordTarget(token, "123"), "{}"));
        }
        for (String channel : Arrays.asList("a b", "../users", "\uff11", "1\n")) {
            sender.enqueue(new OutgoingMessage(new DiscordTarget("secret", channel), "{}"));
        }
        for (String json : Arrays.asList("", "[]", "{", repeat("{\"a\":", 100_000))) {
            sender.enqueue(new OutgoingMessage(TARGET, json));
        }
        enqueue("ok");
        assertEquals("ok", discord.next().content());
    }

    @Test
    void dropsOldestWhenFull() throws Exception {
        open(new Reply(200, null, "{}", 300));
        enqueue("sending");
        assertEquals("sending", discord.next().content());
        for (int i = 0; i <= PendingMessages.CAPACITY; i++) {
            enqueue(Integer.toString(i));
        }
        for (int i = 1; i <= PendingMessages.CAPACITY; i++) {
            assertEquals(Integer.toString(i), discord.next().content());
        }
    }

    @Test
    void sendsLastMessageDuringRateLimit() throws Exception {
        open(LONG_LIMIT);
        enqueue("1", "2");
        assertEquals("1", discord.next().content());
        stopWithLast();
    }

    @Test
    void sendsLastMessageDuringRequest() throws Exception {
        open(new Reply(503, null, "{}", 600));
        enqueue("1", "2");
        assertEquals("1", discord.next().content());
        stopWithLast();
        Thread.sleep(600);
        assertTrue(discord.staysQuiet());
    }

    @Test
    void resendsLastMessage() throws Exception {
        open(new Reply(429, "0.05", "{}", 0), Reply.status(500));
        sender.stopWith(message("last"));
        sender.stop();
        Request first = discord.next();
        assertSameRequest(first, discord.next());
        assertSameRequest(first, discord.next());
    }

    @Test
    void sendsNothingAfterStop() throws Exception {
        open();
        sender.stop();
        sender.stopWith(message("last"));
        enqueue("1");
        assertTrue(discord.staysQuiet());
    }

    @Test
    void describesReplyWithoutTrailingSpace() throws Exception {
        open(new Reply(502, null, "", 0), new Reply(502, null, " \n", 0), new Reply(403, null, "{\"code\":1}", 0));
        DiscordClient client = new DiscordClient(transport, Duration.ofSeconds(1));
        HttpCall request = new MessageRequests(USER_AGENT, discord.apiBase()).create(message("1"));
        assertEquals("HTTP 502", client.send(request).description());
        assertEquals("HTTP 502", client.send(request).description());
        assertEquals("HTTP 403 {\"code\":1}", client.send(request).description());
    }

    private static void assertSameRequest(Request expected, Request actual) {
        assertEquals(expected.toString(), actual.toString());
    }

    private void stopWithLast() throws InterruptedException {
        long start = System.nanoTime();
        sender.stopWith(message("last"));
        assertTrue(System.nanoTime() - start < Duration.ofMillis(300).toNanos());
        enqueue("late");
        assertEquals("last", discord.next().content());
        assertTrue(System.nanoTime() - start < Duration.ofMillis(500).toNanos());
        assertTrue(discord.staysQuiet());
    }

    private void open(Reply... replies) throws IOException {
        discord = new FakeDiscord(replies);
        Duration delay = Duration.ofMillis(10);
        sender = new MessageSender(
                transport, USER_AGENT, discord.apiBase(), Arrays.asList(delay, delay, delay), Duration.ofMillis(800));
        sender.start();
    }

    private void enqueue(String... contents) {
        for (String content : contents) {
            sender.enqueue(message(content));
        }
    }

    private static OutgoingMessage message(String content) {
        return new OutgoingMessage(TARGET, "{\"content\":\"" + content + "\"}");
    }
}
