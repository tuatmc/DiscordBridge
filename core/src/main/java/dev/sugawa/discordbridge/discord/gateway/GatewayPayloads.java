package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Gatewayに送る内容とopcode. */
final class GatewayPayloads {
    /** イベント. */
    static final int DISPATCH = 0;
    /** heartbeat. Discordから来たらすぐに返す. */
    static final int HEARTBEAT = 1;
    /** 再接続の依頼. */
    static final int RECONNECT = 7;
    /** 無効なセッション. */
    static final int INVALID_SESSION = 9;
    /** 接続の直後に来る. */
    static final int HELLO = 10;
    /** heartbeatへの返事. */
    static final int HEARTBEAT_ACK = 11;

    private static final int IDENTIFY = 2;
    private static final int RESUME = 6;
    private static final int GUILDS = 1;
    private static final int GUILD_MESSAGES = 1 << 9;
    private static final int MESSAGE_CONTENT = 1 << 15;
    private static final String LIBRARY_NAME = "DiscordBridge";

    private GatewayPayloads() {}

    /** 新しいセッションを始める. */
    static JsonObject identify(String botToken) {
        JsonObject properties = new JsonObject();
        properties.addProperty("os", System.getProperty("os.name"));
        properties.addProperty("browser", LIBRARY_NAME);
        properties.addProperty("device", LIBRARY_NAME);
        JsonObject data = new JsonObject();
        data.addProperty("token", botToken);
        data.addProperty("intents", GUILDS | GUILD_MESSAGES | MESSAGE_CONTENT);
        data.add("properties", properties);
        return payload(IDENTIFY, data);
    }

    /** 前のセッションを再開する. */
    static JsonObject resume(String botToken, String sessionId, JsonElement sequence) {
        JsonObject data = new JsonObject();
        data.addProperty("token", botToken);
        data.addProperty("session_id", sessionId);
        data.add("seq", sequence);
        return payload(RESUME, data);
    }

    /** 接続を保つ. */
    static JsonObject heartbeat(JsonElement sequence) {
        return payload(HEARTBEAT, sequence);
    }

    private static JsonObject payload(int opcode, JsonElement data) {
        JsonObject payload = new JsonObject();
        payload.addProperty("op", opcode);
        payload.add("d", data);
        return payload;
    }
}
