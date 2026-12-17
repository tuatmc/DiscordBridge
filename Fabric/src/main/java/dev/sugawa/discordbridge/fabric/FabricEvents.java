package dev.sugawa.discordbridge.fabric;

import dev.sugawa.discordbridge.minecraft.MinecraftBridge;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.chat.ChatType;

/** MinecraftBridgeへのイベントの登録. */
final class FabricEvents {
    private FabricEvents() {}

    /** 全てのイベントを登録する. */
    static void register(MinecraftBridge bridge) {
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registries, environment) -> bridge.registerCommands(dispatcher));
        registerServerEvents(bridge);
        registerPlayerEvents(bridge);
    }

    private static void registerServerEvents(MinecraftBridge bridge) {
        ServerLifecycleEvents.SERVER_STARTING.register(bridge::onServerStarting);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> bridge.onServerStarted());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> bridge.onServerStopping());
    }

    private static void registerPlayerEvents(MinecraftBridge bridge) {
        ServerPlayerEvents.JOIN.register(bridge::onPlayerJoin);
        ServerPlayerEvents.LEAVE.register(bridge::onPlayerLeave);
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, chatType) -> {
            if (!isBroadcastCommand(chatType)) {
                bridge.onChat(sender, message.decoratedContent());
            }
        });
        PlayerEvents.ADVANCEMENT.register(bridge::onAdvancement);
        PlayerEvents.DEATH.register(bridge::onDeath);
    }

    /** /say と /me か. Fabric APIのバージョンによっては, これらもCHAT_MESSAGEに来る. */
    private static boolean isBroadcastCommand(ChatType.Bound chatType) {
        return chatType.chatType().is(ChatType.SAY_COMMAND)
                || chatType.chatType().is(ChatType.EMOTE_COMMAND);
    }
}
