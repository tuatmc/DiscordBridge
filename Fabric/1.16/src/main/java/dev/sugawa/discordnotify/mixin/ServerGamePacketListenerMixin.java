package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Finds the player of a chat message. MinecraftServerMixin finds the text. Commands run in the same method, so this
 * looks only at the place that makes the chat line. The low priority puts it before the mixins of mods that replace
 * the line.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 1)
abstract class ServerGamePacketListenerMixin {
    /** From 1.16.4 on, handleChat passes the text to this method, which has no name in the oldest version. */
    private static final String HANDLE_CHAT_TEXT = "method_31286";

    /** The player of this connection. */
    @Shadow
    public ServerPlayer player;

    @Inject(
            method = {"handleChat", HANDLE_CHAT_TEXT},
            at = @At(value = "CONSTANT", args = "stringValue=chat.type.text"))
    private void discordnotify$startChat(CallbackInfo callback) {
        PlayerAction.CHAT.start(player);
    }
}
