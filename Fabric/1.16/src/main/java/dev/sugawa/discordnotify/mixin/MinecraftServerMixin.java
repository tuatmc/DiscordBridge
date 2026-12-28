package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.CommandMessages;
import dev.sugawa.discordnotify.minecraft.PlayerAction;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finds chat messages that were sent. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Shadow
    private PlayerList playerList;

    /** The server gets every message that is sent to all players. The nil UUID stands for the game. */
    @Inject(method = "sendMessage", at = @At("HEAD"))
    private void discordnotify$reportChat(Component message, UUID senderId, CallbackInfo callback) {
        if (senderId.equals(Util.NIL_UUID) || CommandMessages.contains(message)) {
            return;
        }
        ServerPlayer sender = playerList.getPlayer(senderId);
        if (sender != null) {
            PlayerAction.CHAT.start(sender);
            PlayerAction.CHAT.complete(message);
        }
    }
}
