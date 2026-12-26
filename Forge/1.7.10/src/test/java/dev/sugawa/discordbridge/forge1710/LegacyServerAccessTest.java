package dev.sugawa.discordbridge.forge1710;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.sugawa.discordbridge.discord.incoming.ChatLine;
import java.net.URI;
import java.util.List;
import net.minecraft.event.ClickEvent;
import net.minecraft.util.IChatComponent;
import org.junit.jupiter.api.Test;

class LegacyServerAccessTest {
    @Test
    void linksAttachmentNamesWithoutMakingTheMessageClickable() {
        IChatComponent message = LegacyServerAccess.toComponent(new ChatLine(
                "<Alice> こんにちは  ",
                List.of(new ChatLine.Attachment("画像.png", URI.create("https://example.test/image.png")))));
        assertEquals("<Alice> こんにちは [画像.png]", message.getUnformattedText());
        assertNull(message.getChatStyle().getChatClickEvent());
        IChatComponent attachment = (IChatComponent) message.getSiblings().get(1);
        assertEquals(
                ClickEvent.Action.OPEN_URL,
                attachment.getChatStyle().getChatClickEvent().getAction());
        assertEquals(
                "https://example.test/image.png",
                attachment.getChatStyle().getChatClickEvent().getValue());
    }
}
