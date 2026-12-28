package dev.sugawa.discordnotify.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import java.net.URI;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class ChatLineJsonTest {
    @Test
    void writesOnlyTheTextWithoutAttachments() {
        ChatLine line = new ChatLine("<Alex> \"hi\" ", Collections.emptyList());
        assertEquals("<Alex> \"hi\"", JsonText.render(ChatLineJson.write(line), null));
        assertFalse(ChatLineJson.write(line).contains("extra"));
    }

    @Test
    void linksTheAttachments() {
        ChatLine.Attachment image = new ChatLine.Attachment("a.png", URI.create("https://example.com/a.png?x=1&y=2"));
        assertEquals(
                "{\"text\":\"<Alex>\",\"extra\":[\" \",{\"text\":\"[a.png]\",\"clickEvent\":"
                        + "{\"action\":\"open_url\",\"value\":\"https://example.com/a.png?x=1&y=2\"}}]}",
                ChatLineJson.write(new ChatLine("<Alex> ", Collections.singletonList(image))));
    }
}
