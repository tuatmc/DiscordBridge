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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;

/** The running server. */
final class ServerAccess implements MinecraftAccess {
    /** Renamed in Minecraft 1.11. */
    private static final List<String> ENGLISH = Arrays.asList("en_US.lang", "en_us.lang");

    private final MinecraftServer server;
    private final Path serverDirectory;
    private final OnlinePlayers players;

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
        return ENGLISH.stream()
                .map(name -> MinecraftServer.class.getResourceAsStream("/assets/minecraft/lang/" + name))
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new FileNotFoundException("No language file of Minecraft: " + ENGLISH));
    }

    @Override
    public void broadcast(ChatLine line) {
        ITextComponent message = ITextComponent.Serializer.jsonToComponent(ChatLineJson.write(line));
        server.addScheduledTask(() -> broadcastWhileRunning(message));
    }

    /** Does nothing after a stop, because addScheduledTask then runs on the calling thread. */
    private void broadcastWhileRunning(ITextComponent message) {
        if (server.isCallingFromMinecraftThread() && !server.isServerStopped()) {
            server.getPlayerList().sendMessage(message);
        }
    }
}
