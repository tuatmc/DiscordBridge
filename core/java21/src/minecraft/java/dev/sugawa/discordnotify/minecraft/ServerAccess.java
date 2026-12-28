package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFormat;
import dev.sugawa.discordnotify.minecraft.version.OpenUrlEvents;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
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

/** The running server. */
public final class ServerAccess implements MinecraftAccess {
    private static final String ENGLISH = "assets/minecraft/lang/en_us.json";

    private final MinecraftServer server;
    private final Path serverDirectory;

    /** Takes the server and its directory. */
    public ServerAccess(MinecraftServer server, Path serverDirectory) {
        this.server = server;
        this.serverDirectory = serverDirectory;
    }

    @Override
    public String version() {
        return server.getServerVersion();
    }

    @Override
    public Path serverDirectory() {
        return serverDirectory;
    }

    @Override
    public LanguageFormat languageFormat() {
        return new JsonFormat();
    }

    /** Prefers the file in the Minecraft jar, because on Fabric the jars of mods are found first. */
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

    /** Does nothing after a stop, because execute then runs on the calling thread. */
    private void broadcastWhileRunning(Component message) {
        if (server.isSameThread() && !server.isStopped()) {
            server.getPlayerList().broadcastSystemMessage(message, false);
        }
    }

    /** The text, followed by a [file name] for each attachment that opens its URL. */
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
