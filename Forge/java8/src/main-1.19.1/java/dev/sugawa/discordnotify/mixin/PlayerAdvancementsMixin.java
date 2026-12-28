package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Finds the player who earns an advancement. DisplayInfoMixin finds the advancement. */
@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    private static final String AWARD = "m_135988_";

    /** AdvancementRewards.grant */
    private static final String GRANT =
            "Lnet/minecraft/advancements/AdvancementRewards;m_9989_(Lnet/minecraft/server/level/ServerPlayer;)V";

    /** The rewards are given only once, when the advancement is earned. They can award other advancements. */
    @Inject(
            method = AWARD,
            at = @At(value = "INVOKE", target = GRANT, shift = At.Shift.AFTER, remap = false),
            remap = false)
    private void discordnotify$startAdvancement(CallbackInfoReturnable<Boolean> callback) {
        PlayerAction.ADVANCEMENT.start(((PlayerAdvancements) (Object) this).player);
    }

    @Inject(method = AWARD, at = @At("RETURN"), remap = false)
    private void discordnotify$endAdvancement(CallbackInfoReturnable<Boolean> callback) {
        PlayerAction.ADVANCEMENT.end();
    }
}
