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
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.ITextComponent;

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
        return server.getMinecraftVersion();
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
        ITextComponent message = ITextComponent.Serializer.func_240643_a_(ChatLineJson.write(line));
        server.execute(() -> broadcastWhileRunning(message));
    }

    /** Does nothing after a stop, because the server then runs tasks on the calling thread. */
    private void broadcastWhileRunning(ITextComponent message) {
        if (server.isOnExecutionThread() && !server.isServerStopped()) {
            server.getPlayerList().func_232641_a_(message, ChatType.SYSTEM, Util.DUMMY_UUID);
        }
    }
}
