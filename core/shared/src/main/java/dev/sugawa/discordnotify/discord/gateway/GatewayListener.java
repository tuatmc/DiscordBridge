package dev.sugawa.discordnotify.discord.gateway;

import com.google.gson.JsonObject;

/** Receives gateway events. */
public interface GatewayListener {
    /** Receives a message, on the thread DiscordNotify-Gateway. Never called for old, closed connections. */
    void onMessageCreate(JsonObject message, String selfUserId);
}
