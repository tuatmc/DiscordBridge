package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.language.JsonFormat;
import dev.sugawa.discordnotify.language.LanguageFormat;
import dev.sugawa.discordnotify.platform.MinecraftAccess;
import dev.sugawa.discordnotify.text.ChatLineJson;
import dev.sugawa.discordnotify.util.Json;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/** The running server. */
final class ServerAccess implements MinecraftAccess {
    private final MinecraftServer server;
    private final Path serverDirectory;

    /** Takes the server and its directory. */
    ServerAccess(MinecraftServer server, Path serverDirectory) {
        this.server = server;
        this.serverDirectory = serverDirectory;
    }

    /** Reads it like the game does, because getServerVersion has another name in the jar of Forge from 1.20.2. */
    @Override
    public String version() {
        try (Reader json = new InputStreamReader(openGameFile("version.json"), StandardCharsets.UTF_8)) {
            return Json.parse(json).getAsJsonObject().get("name").getAsString();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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
        return openGameFile("assets/minecraft/lang/en_us.json");
    }

    /** Prefers the file in the Minecraft jar, because on Fabric the jars of mods are found first. */
    private static InputStream openGameFile(String name) throws IOException {
        Optional<URL> file = findInMinecraftJar(name);
        InputStream content =
                file.isPresent() ? file.get().openStream() : MinecraftServer.class.getResourceAsStream("/" + name);
        if (content == null) {
            throw new FileNotFoundException(name);
        }
        return content;
    }

    private static Optional<URL> findInMinecraftJar(String name) throws IOException {
        String classFile = MinecraftServer.class.getName().replace('.', '/') + ".class";
        String classUrl = String.valueOf(MinecraftServer.class.getResource("/" + classFile));
        String expected = classUrl.replace(classFile, name);
        return Collections.list(MinecraftServer.class.getClassLoader().getResources(name)).stream()
                .filter(url -> url.toString().equals(expected))
                .findFirst();
    }

    @Override
    public void broadcast(ChatLine line) {
        Component message = Component.Serializer.fromJson(ChatLineJson.write(line));
        server.execute(() -> broadcastWhileRunning(message));
    }

    /**
     * Does nothing after a stop, because execute then runs on the calling thread. Sends to each player, because the
     * signature of broadcastSystemMessage changes in 1.19.1.
     */
    private void broadcastWhileRunning(Component message) {
        if (server.isSameThread() && !server.isStopped()) {
            server.sendSystemMessage(message);
            server.getPlayerList().getPlayers().forEach(player -> player.sendSystemMessage(message));
        }
    }
}
