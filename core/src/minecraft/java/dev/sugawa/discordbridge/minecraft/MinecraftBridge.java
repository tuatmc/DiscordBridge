package dev.sugawa.discordbridge.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import dev.sugawa.discordbridge.platform.ConfigProvider;
import dev.sugawa.discordbridge.platform.ModTranslations;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * ランタイムがイベントを渡す窓口. 今は空の実装.
 * コンストラクタと registerCommands を除き, サーバースレッドから呼ぶ.
 */
public final class MinecraftBridge {
    /** ランタイムの実装を受け取る. */
    public MinecraftBridge(ConfigProvider config, ModTranslations modTranslations) {}

    /** コマンドを登録する. */
    public void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {}

    /** サーバーの開始. */
    public void onServerStarting(MinecraftServer server) {}

    /** サーバーの起動完了. */
    public void onServerStarted() {}

    /** サーバーの停止. 2回呼んでもよい. */
    public void onServerStopping() {}

    /** 参加. */
    public void onPlayerJoin(ServerPlayer player) {}

    /** 退出. */
    public void onPlayerLeave(ServerPlayer player) {}

    /** チャット. */
    public void onChat(ServerPlayer player, Component message) {}

    /** 進捗の達成. 表示の無い進捗 (レシピなど) も渡してよい. */
    public void onAdvancement(ServerPlayer player, AdvancementHolder advancement) {}

    /** 死亡. CombatTracker が消える前 (die の先頭) に呼ぶ. */
    public void onDeath(ServerPlayer player) {}
}
