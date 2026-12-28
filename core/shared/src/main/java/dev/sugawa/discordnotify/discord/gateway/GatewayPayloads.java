package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Payloads and opcodes of the gateway. */
final class GatewayPayloads {
    /** Event. */
    static final int DISPATCH = 0;
    /** Heartbeat. Has to be answered at once if Discord sends it. */
    static final int HEARTBEAT = 1;
    /** Request to reconnect. */
    static final int RECONNECT = 7;
    /** Invalid session. */
    static final int INVALID_SESSION = 9;
    /** Comes right after connecting. */
    static final int HELLO = 10;
    /** Answer to a heartbeat. */
    static final int HEARTBEAT_ACK = 11;

    private static final int IDENTIFY = 2;
    private static final int RESUME = 6;
    private static final int GUILDS = 1;
    private static final int GUILD_MESSAGES = 1 << 9;
    private static final int MESSAGE_CONTENT = 1 << 15;
    private static final String LIBRARY_NAME = "DiscordNotify";

    private GatewayPayloads() {}

    /** Starts a new session. */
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

    /** Resumes the previous session. */
    static JsonObject resume(String botToken, String sessionId, JsonElement sequence) {
        JsonObject data = new JsonObject();
        data.addProperty("token", botToken);
        data.addProperty("session_id", sessionId);
        data.add("seq", sequence);
        return payload(RESUME, data);
    }

    /** Keeps the connection alive. */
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
