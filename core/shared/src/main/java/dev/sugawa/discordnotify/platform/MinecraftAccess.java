package dev.sugawa.discordnotify.platform;

import dev.sugawa.discordnotify.discord.incoming.ChatLine;
import dev.sugawa.discordnotify.language.LanguageFormat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/** What the core needs from the Minecraft server. */
public interface MinecraftAccess {
    /** The Minecraft version. */
    String version();

    /** The directory of the server. */
    Path serverDirectory();

    /** The format of the language files, also of those in mods. */
    LanguageFormat languageFormat();

    /** Opens the English language file in the server jar. */
    InputStream openEnglish() throws IOException;

    /** Shows a line in the chat of everyone. Safe to call from any thread. */
    void broadcast(ChatLine line);
}
