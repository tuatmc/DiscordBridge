package dev.sugawa.discordbridge.discord.incoming;

import java.net.URI;
import java.util.List;

/** Minecraftのチャットに表示する1行. */
public record ChatLine(String text, List<Attachment> attachments) {
    /** 添付ファイル. */
    public record Attachment(String fileName, URI url) {}
}
