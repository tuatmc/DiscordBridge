package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.net.URI;
import java.util.Optional;

/** What Resume needs. Starts with READY and is dropped when resuming is impossible. */
final class ResumeState {
    private JsonElement sequence = JsonNull.INSTANCE;
    private String sessionId;
    private URI resumeUrl;
    private String selfUserId;

    /** Starts with the content of READY. */
    void begin(JsonObject ready) {
        sessionId = ready.get("session_id").getAsString();
        resumeUrl =
                JsonFields.text(ready, "resume_gateway_url").map(URI::create).orElse(null);
        selfUserId = ready.getAsJsonObject("user").get("id").getAsString();
    }

    /** Remembers the number of the last event. */
    void track(JsonObject payload) {
        JsonElement received = payload.get("s");
        if (received != null && received.isJsonPrimitive()) {
            sequence = received;
        }
    }

    /** Gives up resuming, so that Identify comes next. */
    void forget() {
        sequence = JsonNull.INSTANCE;
        sessionId = null;
        resumeUrl = null;
    }

    /** The URL for resuming. Empty if impossible. */
    Optional<URI> resumeUrl() {
        return Optional.ofNullable(resumeUrl);
    }

    /** The user ID of the bot itself. */
    String selfUserId() {
        return selfUserId;
    }

    /** The answer to Hello: Resume if possible, else Identify. */
    JsonObject greeting(String botToken) {
        return sessionId == null
                ? GatewayPayloads.identify(botToken)
                : GatewayPayloads.resume(botToken, sessionId, sequence);
    }

    /** The current heartbeat. */
    JsonObject heartbeat() {
        return GatewayPayloads.heartbeat(sequence);
    }
}
