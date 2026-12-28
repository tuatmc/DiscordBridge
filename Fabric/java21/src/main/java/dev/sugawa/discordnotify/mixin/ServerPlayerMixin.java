package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.fabric.PlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports deaths. The high priority puts it after other mods, so that deaths they cancel are not reported. */
@Mixin(value = ServerPlayer.class, priority = 10000)
abstract class ServerPlayerMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void discordnotify$fireDeath(DamageSource source, CallbackInfo callback) {
        PlayerEvents.DEATH.invoker().onEvent((ServerPlayer) (Object) this);
    }
}
