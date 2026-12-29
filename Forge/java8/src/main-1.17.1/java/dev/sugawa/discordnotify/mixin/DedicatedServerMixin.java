package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.ServerLifecycle;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Finds the start of the server, because the events of Forge for it move to another package in 1.18. */
@Mixin(DedicatedServer.class)
abstract class DedicatedServerMixin {
    private static final String INIT_SERVER = "m_7038_";

    /** It returns false if the server cannot start. */
    @Inject(method = INIT_SERVER, at = @At("RETURN"), remap = false)
    private void discordnotify$start(CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ()) {
            ServerLifecycle.start((MinecraftServer) (Object) this);
        }
    }
}
