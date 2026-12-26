package dev.sugawa.discordbridge.forge1710;

import dev.sugawa.discordbridge.discord.incoming.ChatLine;
import dev.sugawa.discordbridge.language.LanguageFormat;
import dev.sugawa.discordbridge.platform.MinecraftAccess;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import net.minecraft.event.ClickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

/** 旧MinecraftのAPIとcoreをつなぐ. 受信チャットは必ずサーバーtickへ渡す. */
final class LegacyServerAccess implements MinecraftAccess {
    private static final String ENGLISH = "/assets/minecraft/lang/en_US.lang";
    private final MinecraftServer server;
    private final ServerTasks tasks;

    /** 対象サーバーとサーバーtickへの待ち行列を受け取る. */
    LegacyServerAccess(MinecraftServer server, ServerTasks tasks) {
        this.server = server;
        this.tasks = tasks;
    }

    @Override
    public String version() {
        return "1.7.10";
    }

    @Override
    public Path serverDirectory() {
        return server.getFile(".").toPath().toAbsolutePath().normalize();
    }

    @Override
    public InputStream openEnglish() throws IOException {
        InputStream stream = MinecraftServer.class.getResourceAsStream(ENGLISH);
        if (stream == null) {
            throw new FileNotFoundException(ENGLISH);
        }
        return stream;
    }

    @Override
    public LanguageFormat languageFormat() {
        return LanguageFormat.LEGACY_LANG;
    }

    @Override
    public void broadcast(ChatLine line) {
        tasks.submit(() -> server.getConfigurationManager().sendChatMsg(toComponent(line)));
    }

    /** 本文はそのまま, 添付名だけをクリック可能にする. */
    static IChatComponent toComponent(ChatLine line) {
        IChatComponent message = new ChatComponentText(line.text().stripTrailing());
        for (ChatLine.Attachment attachment : line.attachments()) {
            IChatComponent link = new ChatComponentText("[" + attachment.fileName() + "]");
            link.getChatStyle()
                    .setChatClickEvent(new ClickEvent(
                            ClickEvent.Action.OPEN_URL, attachment.url().toString()));
            message.appendText(" ").appendSibling(link);
        }
        return message;
    }
}
