package dev.sugawa.discordnotify.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import dev.sugawa.discordnotify.BridgeService;
import dev.sugawa.discordnotify.DiscordNotify;
import dev.sugawa.discordnotify.EventGuard;
import dev.sugawa.discordnotify.generated.ModVersion;
import dev.sugawa.discordnotify.minecraft.version.AdvancementDisplays;
import dev.sugawa.discordnotify.net.Transports;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import dev.sugawa.discordnotify.platform.ModTranslations;
import java.nio.file.Path;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Takes the events of the loader. Exceptions are logged and never stop Minecraft.
 * Everything but the constructor and registerCommands is called from the server thread.
 */
public final class MinecraftBridge {
    private final Path serverDirectory;
    private final DiscordNotify bridge;
    private MinecraftServer server;

    /** Takes what the loader provides. */
    public MinecraftBridge(Path serverDirectory, ConfigProvider config, ModTranslations translations) {
        this.serverDirectory = serverDirectory;
        this.bridge = new BridgeService(Transports.create(), ModVersion.VALUE, config, translations);
    }

    /** Registers the commands. */
    public void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        EventGuard.run("register the commands", () -> BridgeCommands.register(dispatcher, bridge.commands()));
    }

    /** The server is starting. */
    public void onServerStarting(MinecraftServer server) {
        this.server = server;
        EventGuard.run("start", () -> bridge.start(new ServerAccess(server, serverDirectory)));
    }

    /** The server has started. */
    public void onServerStarted() {
        EventGuard.run("handle the server start", bridge::serverStarted);
    }

    /** The server is stopping. May be called twice. */
    public void onServerStopping() {
        EventGuard.run("stop", bridge::stop);
    }

    /** A player joined. */
    public void onPlayerJoin(ServerPlayer player) {
        EventGuard.run("handle a player join", () -> bridge.playerJoined(toPlayerInfo(player)));
    }

    /** A player left. */
    public void onPlayerLeave(ServerPlayer player) {
        EventGuard.run("handle a player leave", () -> bridge.playerLeft(toPlayerInfo(player)));
    }

    /** A chat message. */
    public void onChat(ServerPlayer player, Component message) {
        EventGuard.run("handle a chat message", () -> bridge.playerChatted(toPlayerInfo(player), render(message)));
    }

    /**
     * An earned advancement. Advancements without a display, such as recipes, may be passed too.
     * If a fake player advanced its owner, who is online, the owner earned it.
     */
    public void onAdvancement(ServerPlayer player, AdvancementHolder advancement) {
        EventGuard.run("handle an advancement", () -> {
            ServerPlayer online = findOnline(player);
            if (online != null) {
                notifyAdvancement(online, advancement);
            }
        });
    }

    private void notifyAdvancement(ServerPlayer player, AdvancementHolder advancement) {
        advancement
                .value()
                .display()
                .filter(display -> AdvancementDisplays.announcesToChat(display, server))
                .map(display -> AdvancementDisplays.title(display, server))
                .ifPresent(title -> bridge.advancementEarned(toPlayerInfo(player), render(title)));
    }

    /** A death. Called at the head of die, before the CombatTracker is reset. Ignores fake players, who are not online. */
    public void onDeath(ServerPlayer player) {
        EventGuard.run("handle a player death", () -> {
            if (findOnline(player) == player) {
                bridge.playerDied(toPlayerInfo(player), render(deathMessage(player)));
            }
        });
    }

    /** The player with this UUID who is online or joining. Null if there is none. */
    private ServerPlayer findOnline(ServerPlayer player) {
        return OnlinePlayers.find(server, player.getUUID());
    }

    private static Component deathMessage(ServerPlayer player) {
        return player.getCombatTracker().getDeathMessage();
    }

    private PlayerInfo toPlayerInfo(ServerPlayer player) {
        return new PlayerInfo(player.getScoreboardName(), render(player.getDisplayName()));
    }

    private String render(Component component) {
        return ComponentText.render(component, bridge.translations());
    }
}
