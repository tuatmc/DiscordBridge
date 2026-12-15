package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonObject;

/** Gatewayのイベントの受け取り手. */
public interface GatewayListener {
    /** メッセージを受け取る. DiscordBridge-Gateway スレッドから呼ぶ. 閉じた古い接続のイベントは捨て, 呼ばない. */
    void onMessageCreate(JsonObject message, String selfUserId);
}
