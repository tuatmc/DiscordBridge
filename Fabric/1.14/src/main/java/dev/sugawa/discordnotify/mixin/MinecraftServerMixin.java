package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.fabric.ServerEvents;
import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports the stop of the server, and finds the text of a chat message that was sent. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "stopServer", at = @At("HEAD"))
    private void discordnotify$fireStopping(CallbackInfo callback) {
        ServerEvents.STOPPING.invoker().onEvent((MinecraftServer) (Object) this);
    }

    /** The server gets every message that is sent to all players. */
    @Inject(method = "sendMessage", at = @At("HEAD"))
    private void discordnotify$completeChat(Component message, CallbackInfo callback) {
        PlayerAction.CHAT.complete(message);
    }
}
