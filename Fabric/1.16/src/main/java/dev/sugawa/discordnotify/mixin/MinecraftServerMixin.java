package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finds the text of a chat message that was sent. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    /**
     * The server gets every message that is sent to all players. The UUID does not show whether it is chat, because
     * commands and other mods also use that of a player, or null.
     */
    @Inject(method = "sendMessage", at = @At("HEAD"))
    private void discordnotify$completeChat(Component message, UUID senderId, CallbackInfo callback) {
        PlayerAction.CHAT.complete(message);
    }
}
