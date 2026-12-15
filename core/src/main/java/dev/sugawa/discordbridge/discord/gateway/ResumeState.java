package dev.sugawa.discordbridge.discord.gateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.net.URI;
import java.util.Optional;

/** Resumeに必要な状態. READYで始まり, 再開できないと分かったら捨てる. */
final class ResumeState {
    private JsonElement sequence = JsonNull.INSTANCE;
    private String sessionId;
    private URI resumeUrl;
    private String selfUserId;

    /** READYの内容で始める. */
    void begin(JsonObject ready) {
        sessionId = ready.get("session_id").getAsString();
        resumeUrl =
                JsonFields.text(ready, "resume_gateway_url").map(URI::create).orElse(null);
        selfUserId = ready.getAsJsonObject("user").get("id").getAsString();
    }

    /** 最後に受けたイベントの番号を覚える. */
    void track(JsonObject payload) {
        JsonElement received = payload.get("s");
        if (received != null && received.isJsonPrimitive()) {
            sequence = received;
        }
    }

    /** 再開をあきらめ, 次はIdentifyする. */
    void forget() {
        sequence = JsonNull.INSTANCE;
        sessionId = null;
        resumeUrl = null;
    }

    /** 再開に使うURL. 再開できないなら空. */
    Optional<URI> resumeUrl() {
        return Optional.ofNullable(resumeUrl);
    }

    /** Bot自身のユーザーID. */
    String selfUserId() {
        return selfUserId;
    }

    /** Helloへの返事. 再開できればResume, できなければIdentify. */
    JsonObject greeting(String botToken) {
        return sessionId == null
                ? GatewayPayloads.identify(botToken)
                : GatewayPayloads.resume(botToken, sessionId, sequence);
    }

    /** 今のheartbeat. */
    JsonObject heartbeat() {
        return GatewayPayloads.heartbeat(sequence);
    }
}
