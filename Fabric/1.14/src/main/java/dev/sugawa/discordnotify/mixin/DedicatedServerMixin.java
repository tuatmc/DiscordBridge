package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.fabric.ServerEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reports the start of the server. */
@Mixin(DedicatedServer.class)
abstract class DedicatedServerMixin {
    @Inject(method = "initServer", at = @At("HEAD"))
    private void discordnotify$fireStarting(CallbackInfoReturnable<Boolean> callback) {
        ServerEvents.STARTING.invoker().onEvent((MinecraftServer) (Object) this);
    }

    /** It returns false if the server cannot start, for example because the port is in use. */
    @Inject(method = "initServer", at = @At("RETURN"))
    private void discordnotify$fireStarted(CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValue()) {
            ServerEvents.STARTED.invoker().onEvent((MinecraftServer) (Object) this);
        }
    }
}
