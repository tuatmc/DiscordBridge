package dev.sugawa.discordbridge.discord.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.sugawa.discordbridge.config.ConfigItems;
import dev.sugawa.discordbridge.config.ConfigValues;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DiscordTargetTest {
    @Test
    void needsBothTokenAndChannel() {
        assertEquals(Optional.empty(), from("", "1"));
        assertEquals(Optional.empty(), from("secret", ""));
        assertEquals(Optional.of(new DiscordTarget("secret", "1")), from("secret", "1"));
    }

    @Test
    void doesNotPrintToken() {
        OutgoingMessage message = new OutgoingMessage(new DiscordTarget("secret", "1"), "{}");
        assertFalse(message.toString().contains("secret"));
    }

    private static Optional<DiscordTarget> from(String token, String channel) {
        return DiscordTarget.from(ConfigValues.read(path -> {
            if (path.equals(ConfigItems.BOT_TOKEN.path())) {
                return token;
            }
            return path.equals(ConfigItems.CHANNEL_ID.path()) ? channel : null;
        }));
    }
}
