package dev.sugawa.discordbridge.config;

import java.util.Locale;

/** Discordに送る通知の種類. Configに書く順に並べる. */
public enum NotificationType {
    /** 参加. */
    PLAYER_JOIN,
    /** 退出. */
    PLAYER_LEAVE,
    /** チャット. */
    CHAT,
    /** 進捗の達成. */
    ADVANCEMENT,
    /** 死亡. */
    DEATH,
    /** サーバーの起動. */
    SERVER_START,
    /** サーバーの停止. */
    SERVER_STOP,
    /** 設定の再読み込み. */
    BOTRELOAD;

    /** Configとコマンドで使う名前. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
