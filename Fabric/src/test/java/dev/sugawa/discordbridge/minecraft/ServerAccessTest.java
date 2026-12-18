package dev.sugawa.discordbridge.minecraft;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.sugawa.discordbridge.discord.incoming.ChatLine;
import dev.sugawa.discordbridge.discord.incoming.ChatLine.Attachment;
import java.net.URI;
import java.util.List;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class ServerAccessTest {
    @Test
    void linksOnlyFileNames() {
        URI url = URI.create("https://cdn.discordapp.com/a.png?ex=1&is=2");
        Component message = ServerAccess.toComponent(
                new ChatLine("§9<A>§r ", List.of(new Attachment("a.png", url), new Attachment("b.txt", url))));
        assertEquals("§9<A>§r [a.png] [b.txt]", message.getString());
        assertEquals(
                2,
                message.getSiblings().stream()
                        .filter(part -> new ClickEvent.OpenUrl(url)
                                .equals(part.getStyle().getClickEvent()))
                        .filter(part -> part.getString().startsWith("["))
                        .count());
    }
}
