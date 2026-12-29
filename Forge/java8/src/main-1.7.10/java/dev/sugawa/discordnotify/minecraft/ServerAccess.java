package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.language.LangFormat;
import dev.sugawa.discordnotify.language.LanguageFormat;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import dev.sugawa.discordnotify.text.ChatLineJson;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IChatComponent;

/** The running server. */
final class ServerAccess implements MinecraftAccess {
    private static final String ENGLISH = "/assets/minecraft/lang/en_US.lang";

    private final MinecraftServer server;
    private final Path serverDirectory;
    private final OnlinePlayers players;
    /** Other threads add to it, because this Minecraft cannot run tasks for them. */
    private final Queue<IChatComponent> waiting = new ConcurrentLinkedQueue<>();

    /** Takes the server and its directory. */
    ServerAccess(MinecraftServer server, Path serverDirectory) {
        this.server = server;
        this.serverDirectory = serverDirectory;
        this.players = new OnlinePlayers(server);
    }

    /** The players. */
    OnlinePlayers players() {
        return players;
    }

    @Override
    public String version() {
        return server.getMinecraftVersion();
    }

    @Override
    public Path serverDirectory() {
        return serverDirectory;
    }

    @Override
    public LanguageFormat languageFormat() {
        return new LangFormat();
    }

    @Override
    public InputStream openEnglish() throws IOException {
        InputStream file = MinecraftServer.class.getResourceAsStream(ENGLISH);
        if (file == null) {
            throw new FileNotFoundException(ENGLISH);
        }
        return file;
    }

    /** Waits for broadcastWaiting. */
    @Override
    public void broadcast(ChatLine line) {
        waiting.add(IChatComponent.Serializer.jsonToComponent(ChatLineJson.write(line)));
    }

    /** Sends what is waiting. Called from the server thread. */
    void broadcastWaiting() {
        for (IChatComponent message = waiting.poll(); message != null; message = waiting.poll()) {
            server.getConfigurationManager().sendChatMsg(message);
        }
    }
}
