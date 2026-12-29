package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.ServerLifecycle;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finds the end of the server, while the players are still connected. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    private static final String STOP_SERVER = "m_7041_";

    @Inject(method = STOP_SERVER, at = @At("HEAD"), remap = false)
    private void discordnotify$stop(CallbackInfo callback) {
        ServerLifecycle.stop();
    }
}
