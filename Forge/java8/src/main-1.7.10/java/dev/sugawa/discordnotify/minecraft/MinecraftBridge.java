package dev.sugawa.discordnotify.minecraft;

import dev.sugawa.discordnotify.BridgeService;
import dev.sugawa.discordnotify.DiscordNotify;
import dev.sugawa.discordnotify.EventGuard;
import dev.sugawa.discordnotify.generated.ModVersion;
import dev.sugawa.discordnotify.net.Transports;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.command.ICommand;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.stats.Achievement;
import net.minecraft.stats.StatisticsFile;
import net.minecraft.util.IChatComponent;

/**
 * Takes the events of the loader. Exceptions are logged and never stop Minecraft.
 * Everything is called from the server thread, except commands from RCON, which the game runs on the thread of RCON.
 */
public final class MinecraftBridge {
    private final Path serverDirectory;
    private final DiscordNotify bridge;
    private ServerAccess server;

    /** Takes what the loader provides. */
    public MinecraftBridge(Path serverDirectory, ConfigProvider config, ModTranslations translations) {
        this.serverDirectory = serverDirectory;
        this.bridge = new BridgeService(Transports.create(), ModVersion.VALUE, config, translations);
    }

    /** The server is starting. */
    public void onServerStarting(MinecraftServer minecraft) {
        server = new ServerAccess(minecraft, serverDirectory);
        EventGuard.run("start", () -> bridge.start(server));
    }

    /** Registers the commands. Called after onServerStarting. */
    public void registerCommands(Consumer<ICommand> registry) {
        EventGuard.run(
                "register the commands", () -> registry.accept(new BridgeCommand(bridge.commands(), server.players())));
    }

    /** The server has started. */
    public void onServerStarted() {
        EventGuard.run("handle the server start", bridge::serverStarted);
    }

    /** A tick ends. */
    public void onServerTick() {
        EventGuard.run("show messages from Discord", server::broadcastWaiting);
    }

    /** The server is stopping. May be called twice. */
    public void onServerStopping() {
        EventGuard.run("stop", bridge::stop);
    }

    /** A player joined. */
    public void onPlayerJoin(EntityPlayerMP player) {
        EventGuard.run("handle a player join", () -> bridge.playerJoined(toPlayerInfo(player)));
    }

    /** A player left. */
    public void onPlayerLeave(EntityPlayerMP player) {
        EventGuard.run("handle a player leave", () -> bridge.playerLeft(toPlayerInfo(player)));
    }

    /** A chat message. */
    public void onChat(EntityPlayerMP player, IChatComponent message) {
        EventGuard.run("handle a chat message", () -> bridge.playerChatted(toPlayerInfo(player), render(message)));
    }

    /**
     * An achievement, which is not unlocked yet if it is new.
     * Fake players share the progress of the online player with their UUID. Others are ignored.
     */
    public void onAdvancement(EntityPlayerMP player, Achievement achievement) {
        EventGuard.run("handle an achievement", () -> {
            EntityPlayerMP online = server.players().find(player.getUniqueID());
            if (online != null && isUnlockedNow(online.getStatFile(), achievement)) {
                bridge.advancementEarned(toPlayerInfo(online), render(achievement.getStatName()));
            }
        });
    }

    /** The game ignores an achievement that the player has already, or whose parent is missing. */
    private static boolean isUnlockedNow(StatisticsFile statistics, Achievement achievement) {
        return !statistics.hasAchievementUnlocked(achievement) && statistics.canUnlockAchievement(achievement);
    }

    /** A death. Called before the CombatTracker is reset. Ignores fake players, who are not online. */
    public void onDeath(EntityPlayerMP player) {
        EventGuard.run("handle a player death", () -> {
            if (server.players().isOnline(player)) {
                bridge.playerDied(toPlayerInfo(player), render(deathMessage(player)));
            }
        });
    }

    private IChatComponent deathMessage(EntityPlayerMP player) {
        return new DeathMessage(player.getCombatTracker(), bridge.translations()).translatable();
    }

    private PlayerInfo toPlayerInfo(EntityPlayerMP player) {
        return new PlayerInfo(player.getGameProfile().getName(), render(player.getFormattedCommandSenderName()));
    }

    private String render(IChatComponent component) {
        return ComponentText.render(component, bridge.translations());
    }
}
