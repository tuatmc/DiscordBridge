package dev.sugawa.discordnotify;

import dev.sugawa.discordnotify.command.CommandService;
import dev.sugawa.discordnotify.language.Translations;
import dev.sugawa.discordnotify.notification.PlayerInfo;
import dev.sugawa.discordnotify.platform.MinecraftAccess;

/** Minecraft側から呼ぶDiscordNotifyの窓口. */
public interface DiscordNotify {
    /** Configと翻訳を読む. まだ接続しない. */
    void start(MinecraftAccess minecraft);

    /** Gatewayに接続し, 起動を通知する. */
    void serverStarted();

    /** 停止を通知して閉じる. 以降の通知は捨てる. 2回目は何もしない. */
    void stop();

    /** 参加を通知する. */
    void playerJoined(PlayerInfo player);

    /** 退出を通知する. */
    void playerLeft(PlayerInfo player);

    /** チャットを通知する. */
    void playerChatted(PlayerInfo player, String message);

    /** 進捗の達成を通知する. */
    void advancementEarned(PlayerInfo player, String advancementTitle);

    /** 死亡を通知する. */
    void playerDied(PlayerInfo player, String deathMessage);

    /** 今の言語の翻訳. */
    Translations translations();

    /** コマンドの処理. */
    CommandService commands();
}
