package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFormat;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import dev.sugawa.discordnotify.text.ChatLineJson;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import net.minecraft.Util;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/** The running server. */
final class ServerAccess implements MinecraftAccess {
    private static final String ENGLISH = "/assets/minecraft/lang/en_us.json";

    private final MinecraftServer server;
    private final Path serverDirectory;

    /** Takes the server and its directory. */
    ServerAccess(MinecraftServer server, Path serverDirectory) {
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

    @Override
    public InputStream openEnglish() throws IOException {
        InputStream content = MinecraftServer.class.getResourceAsStream(ENGLISH);
        if (content == null) {
            throw new FileNotFoundException(ENGLISH);
        }
        return content;
    }

    @Override
    public void broadcast(ChatLine line) {
        Component message = Component.Serializer.fromJson(ChatLineJson.write(line));
        server.execute(() -> broadcastWhileRunning(message));
    }

    /** Does nothing after a stop, because the server then runs tasks on the calling thread. */
    private void broadcastWhileRunning(Component message) {
        if (server.isSameThread() && !server.isStopped()) {
            server.getPlayerList().broadcastMessage(message, ChatType.SYSTEM, Util.NIL_UUID);
        }
    }
}
