package dev.sugawa.discordbridge.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import dev.sugawa.discordbridge.BridgeService;
import dev.sugawa.discordbridge.DiscordBridge;
import dev.sugawa.discordbridge.minecraft.version.AdvancementDisplays;
import dev.sugawa.discordbridge.notification.PlayerInfo;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import dev.sugawa.discordbridge.platform.ModTranslations;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ランタイムがイベントを渡す窓口. 例外はログに出し, Minecraftを止めない.
 * コンストラクタと registerCommands を除き, サーバースレッドから呼ぶ.
 */
public final class MinecraftBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");

    private final DiscordBridge bridge;

    /** ランタイムの実装を受け取る. */
    public MinecraftBridge(ConfigProvider config, ModTranslations modTranslations) {
        this.bridge = new BridgeService(config, modTranslations);
    }

    /** コマンドを登録する. */
    public void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        runSafely("register the commands", () -> BridgeCommands.register(dispatcher, bridge.commands()));
    }

    /** サーバーの開始. */
    public void onServerStarting(MinecraftServer server) {
        runSafely("start", () -> bridge.start(new ServerAccess(server)));
    }

    /** サーバーの起動完了. */
    public void onServerStarted() {
        runSafely("handle the server start", bridge::serverStarted);
    }

    /** サーバーの停止. 2回呼んでもよい. */
    public void onServerStopping() {
        runSafely("stop", bridge::stop);
    }

    /** 参加. */
    public void onPlayerJoin(ServerPlayer player) {
        runSafely("handle a player join", () -> bridge.playerJoined(toPlayerInfo(player)));
    }

    /** 退出. */
    public void onPlayerLeave(ServerPlayer player) {
        runSafely("handle a player leave", () -> bridge.playerLeft(toPlayerInfo(player)));
    }

    /** チャット. */
    public void onChat(ServerPlayer player, Component message) {
        runSafely("handle a chat message", () -> bridge.playerChatted(toPlayerInfo(player), render(message)));
    }

    /**
     * 進捗の達成. 表示の無い進捗 (レシピなど) も渡してよい.
     * 偽のプレイヤーが参加中の持ち主の進捗を進めたときは, 持ち主の達成とする.
     */
    public void onAdvancement(ServerPlayer player, AdvancementHolder advancement) {
        runSafely("handle an advancement", () -> {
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
                .filter(AdvancementDisplays::announcesToChat)
                .map(AdvancementDisplays::title)
                .ifPresent(title -> bridge.advancementEarned(toPlayerInfo(player), render(title)));
    }

    /** 死亡. CombatTracker が消える前 (die の先頭) に呼ぶ. 参加していない偽のプレイヤーは通知しない. */
    public void onDeath(ServerPlayer player) {
        runSafely("handle a player death", () -> {
            if (findOnline(player) == player) {
                bridge.playerDied(toPlayerInfo(player), render(deathMessage(player)));
            }
        });
    }

    /** 同じUUIDで参加しているか, 参加の途中のプレイヤー. いなければ null. */
    private static ServerPlayer findOnline(ServerPlayer player) {
        return OnlinePlayers.find(player.level().getServer(), player.getUUID());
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

    private static void runSafely(String action, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.error("Failed to {}", action, e);
        }
    }
}
