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
    private static final String LOG_CHAT_MESSAGE = "m_241158_";

    /** Changes nothing. Unlike Inject, it takes only the text. */
    @ModifyVariable(method = LOG_CHAT_MESSAGE, at = @At("HEAD"), argsOnly = true, remap = false)
    private Component discordnotify$completeChat(Component message) {
        PlayerAction.CHAT.complete(message);
        return message;
    }
}
