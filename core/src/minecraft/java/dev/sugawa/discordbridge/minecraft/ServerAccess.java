package dev.sugawa.discordbridge.minecraft;

import dev.sugawa.discordbridge.discord.incoming.ChatLine;
import dev.sugawa.discordbridge.minecraft.version.OpenUrlEvents;
import dev.sugawa.discordbridge.platform.MinecraftAccess;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;

/** 動いているサーバーの機能. */
public final class ServerAccess implements MinecraftAccess {
    private static final String ENGLISH = "assets/minecraft/lang/en_us.json";

    private final MinecraftServer server;

    /** サーバーを受け取る. */
    public ServerAccess(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public String version() {
        return server.getServerVersion();
    }

    @Override
    public Path serverDirectory() {
        return server.getServerDirectory();
    }

    /** FabricではModのjarが先に見つかるので, Minecraftのjarのものを優先する. */
    @Override
    public InputStream openEnglish() throws IOException {
        Optional<URL> english = findInMinecraftJar();
        InputStream json = english.isPresent()
                ? english.get().openStream()
                : MinecraftServer.class.getResourceAsStream("/" + ENGLISH);
        if (json == null) {
            throw new FileNotFoundException(ENGLISH);
        }
        return json;
    }

    private static Optional<URL> findInMinecraftJar() throws IOException {
        String classFile = MinecraftServer.class.getName().replace('.', '/') + ".class";
        String classUrl = String.valueOf(MinecraftServer.class.getResource("/" + classFile));
        String expected = classUrl.replace(classFile, ENGLISH);
        return Collections.list(MinecraftServer.class.getClassLoader().getResources(ENGLISH)).stream()
                .filter(url -> url.toString().equals(expected))
                .findFirst();
    }

    @Override
    public void broadcast(ChatLine line) {
        Component message = toComponent(line);
        server.execute(() -> broadcastWhileRunning(message));
    }

    /** 停止した後の execute は呼び出し元のスレッドで動くので, その時は何もしない. */
    private void broadcastWhileRunning(Component message) {
        if (server.isSameThread() && !server.isStopped()) {
            server.getPlayerList().broadcastSystemMessage(message, false);
        }
    }

    /** 本文の後に, クリックでURLを開く [ファイル名] を並べる. */
    static Component toComponent(ChatLine line) {
        MutableComponent message = Component.literal(line.text().stripTrailing());
        for (ChatLine.Attachment attachment : line.attachments()) {
            message.append(" ").append(toLink(attachment));
        }
        return message;
    }

    private static Component toLink(ChatLine.Attachment attachment) {
        return Component.literal("[" + attachment.fileName() + "]")
                .withStyle(style -> style.withClickEvent(OpenUrlEvents.create(attachment.url())));
    }
}
