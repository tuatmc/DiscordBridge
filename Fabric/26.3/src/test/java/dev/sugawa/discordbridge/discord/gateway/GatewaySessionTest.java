package dev.sugawa.discordbridge.discord.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class GatewaySessionTest {
    @Test
    void omitsMissingReasonWithoutTrailingSpace() {
        assertEquals("connection lost", GatewaySession.describeLoss(1006, ""));
        assertEquals("code 4009", GatewaySession.describeLoss(4009, ""));
    }

    @Test
    void keepsGivenReason() {
        assertEquals("unexpected payload", GatewaySession.describeLoss(1006, "unexpected payload"));
        assertEquals("code 4009 Session timed out", GatewaySession.describeLoss(4009, "Session timed out"));
    }
}
