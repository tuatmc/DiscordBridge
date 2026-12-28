package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Finds the text of a chat message that was sent. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    /**
     * Changes nothing. Unlike Inject, it takes only the text, because the other parameters change in 1.19.1. The
     * method is called logChatMessage from then on, but keeps its name in the jar.
     */
    @ModifyVariable(method = "logMessageFrom", at = @At("HEAD"), argsOnly = true)
    private Component discordnotify$completeChat(Component message) {
        PlayerAction.CHAT.complete(message);
        return message;
    }
}
