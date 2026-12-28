package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Finds the player of a chat message. MinecraftServerMixin finds the text. Commands run in the same method, so this
 * looks only at the call that sends the chat message.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerMixin {
    private static final String BROADCAST =
            "Lnet/minecraft/server/players/PlayerList;broadcastMessage(Lnet/minecraft/network/chat/Component;Z)V";

    /** The player of this connection. */
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleChat", at = @At(value = "INVOKE", target = BROADCAST))
    private void discordnotify$startChat(ServerboundChatPacket packet, CallbackInfo callback) {
        PlayerAction.CHAT.start(player);
    }

    @Inject(method = "handleChat", at = @At(value = "INVOKE", target = BROADCAST, shift = At.Shift.AFTER))
    private void discordnotify$endChat(ServerboundChatPacket packet, CallbackInfo callback) {
        PlayerAction.CHAT.end();
    }
}
