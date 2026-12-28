package dev.sugawa.discordnotify.discord.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NameTableTest {
    private final NameTable names = new NameTable();

    @BeforeEach
    void createGuild() {
        apply(
                "GUILD_CREATE",
                "{\"id\":\"1\",\"name\":\"guild\",\"channels\":[{\"id\":\"2\",\"name\":\"general\"}],"
                        + "\"threads\":[{\"id\":\"3\",\"name\":\"thread\"}],\"roles\":[{\"id\":\"4\",\"name\":\"admin\"}]}");
    }

    @Test
    void followsChanges() {
        apply("GUILD_UPDATE", "{\"id\":\"1\",\"name\":\"renamed\"}");
        apply("CHANNEL_UPDATE", "{\"guild_id\":\"1\",\"id\":\"2\",\"name\":\"lobby\"}");
        apply("THREAD_DELETE", "{\"guild_id\":\"1\",\"id\":\"3\"}");
        apply("GUILD_ROLE_UPDATE", "{\"guild_id\":\"1\",\"role\":{\"id\":\"4\",\"name\":\"owner\"}}");
        assertNames("renamed", "lobby", null, "owner");
    }

    @Test
    void keepsNamesDuringOutage() {
        apply("READY", "{\"guilds\":[{\"id\":\"1\",\"unavailable\":true}]}");
        apply("GUILD_DELETE", "{\"id\":\"1\",\"unavailable\":true}");
        apply("GUILD_CREATE", "{\"id\":\"1\",\"unavailable\":true}");
        assertNames("guild", "general", "thread", "admin");
    }

    @Test
    void doesNotNameHiddenChannel() {
        apply("CHANNEL_UPDATE", "{\"guild_id\":\"1\",\"id\":\"2\",\"name\":\"___hidden___\",\"flags\":131072}");
        assertNames("guild", null, "thread", "admin");
    }

    @Test
    void forgetsLeftGuild() {
        apply("GUILD_DELETE", "{\"id\":\"1\"}");
        assertNames(null, null, null, null);
    }

    private void apply(String event, String data) {
        names.apply(event, FakeGateway.json(data));
    }

    private void assertNames(String guild, String channel, String thread, String role) {
        assertEquals(Optional.ofNullable(guild), names.guild("1"));
        assertEquals(Optional.ofNullable(channel), names.channel("2"));
        assertEquals(Optional.ofNullable(thread), names.channel("3"));
        assertEquals(Optional.ofNullable(role), names.role("4"));
    }
}
