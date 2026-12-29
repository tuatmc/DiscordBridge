package dev.sugawa.discordnotify.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import dev.sugawa.discordnotify.BridgeService;
import dev.sugawa.discordnotify.DiscordNotify;
import dev.sugawa.discordnotify.EventGuard;
import dev.sugawa.discordnotify.generated.ModVersion;
import dev.sugawa.discordnotify.net.Transports;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.ConfigProvider;
import dev.sugawa.discordnotify.platform.ModTranslations;
import dev.sugawa.discordnotify.text.JsonText;
import java.nio.file.Path;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;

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
    public void registerCommands(CommandDispatcher<CommandSource> dispatcher) {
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
    public void onPlayerJoin(ServerPlayerEntity player) {
        EventGuard.run("handle a player join", () -> bridge.playerJoined(toPlayerInfo(player)));
    }

    /** A player left. */
    public void onPlayerLeave(ServerPlayerEntity player) {
        EventGuard.run("handle a player leave", () -> bridge.playerLeft(toPlayerInfo(player)));
    }

    /** A line of the chat as other mods left it. Null if they removed it, then Minecraft shows nothing. */
    public void onChat(ServerPlayerEntity player, ITextComponent line) {
        EventGuard.run("handle a chat message", () -> {
            if (line != null) {
                bridge.playerChatted(toPlayerInfo(player), render(ChatMessage.in(line)));
            }
        });
    }

    /**
     * The display of an earned advancement, or null if it has none. If a fake player advanced its owner, who is
     * online, the owner earned it.
     */
    public void onAdvancement(ServerPlayerEntity player, DisplayInfo display) {
        EventGuard.run("handle an advancement", () -> {
            ServerPlayerEntity online = findOnline(player);
            if (online != null && display != null && display.shouldAnnounceToChat()) {
                bridge.advancementEarned(toPlayerInfo(online), render(display.getTitle()));
            }
        });
    }

    /** A death, before the CombatTracker is reset. Ignores fake players, who are not online. */
    public void onDeath(ServerPlayerEntity player) {
        EventGuard.run("handle a player death", () -> {
            if (findOnline(player) == player) {
                bridge.playerDied(toPlayerInfo(player), render(deathMessage(player)));
            }
        });
    }

    /** The player with this UUID who is online or joining. Null if there is none. */
    private ServerPlayerEntity findOnline(ServerPlayerEntity player) {
        return OnlinePlayers.find(server, player.getUniqueID());
    }

    private static ITextComponent deathMessage(ServerPlayerEntity player) {
        return player.getCombatTracker().getDeathMessage();
    }

    private PlayerInfo toPlayerInfo(ServerPlayerEntity player) {
        return new PlayerInfo(player.getScoreboardName(), render(player.getDisplayName()));
    }

    private String render(ITextComponent component) {
        return JsonText.render(ITextComponent.Serializer.toJson(component), bridge.translations());
    }
}
