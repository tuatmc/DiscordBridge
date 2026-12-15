package dev.sugawa.discordbridge.mixin;

import dev.sugawa.discordbridge.fabric.PlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** プレイヤーの死亡を伝える. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Unique
    private static final int AFTER_OTHER_MODS = 10000;

    /** ほかのModが死亡を取り消した後に伝えないよう, 最後に呼ばれるようにする. */
    @Inject(method = "die", at = @At("HEAD"), order = AFTER_OTHER_MODS)
    private void discordbridge$fireDeath(DamageSource source, CallbackInfo callback) {
        PlayerEvents.DEATH.invoker().onDeath((ServerPlayer) (Object) this);
    }
}
