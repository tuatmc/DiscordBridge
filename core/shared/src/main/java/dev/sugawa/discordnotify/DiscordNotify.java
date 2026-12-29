package dev.sugawa.discordnotify;

import dev.sugawa.discordnotify.command.CommandService;
import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.MinecraftAccess;

/** What the Minecraft side calls. */
public interface DiscordNotify {
    /** Loads the config and the translations. Does not connect yet. */
    void start(MinecraftAccess minecraft);

    /** Connects to the gateway and sends the start notification. */
    void serverStarted();

    /** Sends the stop notification and closes. Later notifications are dropped. The second call does nothing. */
    void stop();

    /** Notifies that a player joined. */
    void playerJoined(PlayerInfo player);

    /** Notifies that a player left. */
    void playerLeft(PlayerInfo player);

    /** Notifies a chat message. */
    void playerChatted(PlayerInfo player, String message);

    /** Notifies an earned advancement. */
    void advancementEarned(PlayerInfo player, String advancementTitle);

    /** Notifies a death. */
    void playerDied(PlayerInfo player, String deathMessage);

    /** Translations of the current language. */
    Translations translations();

    /** The commands. */
    CommandService commands();
}
