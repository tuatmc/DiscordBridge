package dev.sugawa.discordbridge.discord.gateway;

import java.time.Duration;

/**
 * 接続の時間の設定.
 *
 * @param firstRetry 最短の再接続の間隔
 * @param maxRetry 最長の再接続の間隔
 * @param stable 間隔を最短に戻すまでに接続が続く時間
 * @param openTimeout 接続を始めてからHelloを受けるまでの上限
 */
record GatewayTimings(Duration firstRetry, Duration maxRetry, Duration stable, Duration openTimeout) {
    /** 標準の設定. 失敗と安定をどう繰り返しても, Identifyが1日1000回の上限に届かない値にする. */
    static final GatewayTimings STANDARD = new GatewayTimings(
            Duration.ofSeconds(1), Duration.ofMinutes(2), Duration.ofMinutes(10), Duration.ofSeconds(30));
}
