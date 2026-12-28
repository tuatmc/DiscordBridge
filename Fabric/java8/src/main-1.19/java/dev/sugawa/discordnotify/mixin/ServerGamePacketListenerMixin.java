package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finds the player of a chat message. MinecraftServerMixin finds the text. Commands do not come here. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerMixin {
    /** The player of this connection. */
    @Shadow
    public ServerPlayer player;

    @Inject(method = "broadcastChatMessage", at = @At("HEAD"))
    private void discordnotify$startChat(CallbackInfo callback) {
        PlayerAction.CHAT.start(player);
    }

    /** Also when the game refuses the message. */
    @Inject(method = "broadcastChatMessage", at = @At("RETURN"))
    private void discordnotify$endChat(CallbackInfo callback) {
        PlayerAction.CHAT.end();
    }
}
