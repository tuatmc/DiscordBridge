package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Finds the player who earns an advancement. DisplayInfoMixin finds the advancement. */
@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    /** The rewards are given only once, when the advancement is earned. They can award other advancements. */
    @Inject(
            method = "award",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/advancements/AdvancementRewards;grant(Lnet/minecraft/server/level/ServerPlayer;)V",
                            shift = At.Shift.AFTER))
    private void discordnotify$startAdvancement(CallbackInfoReturnable<Boolean> callback) {
        PlayerAction.ADVANCEMENT.start(player);
    }

    @Inject(method = "award", at = @At("RETURN"))
    private void discordnotify$endAdvancement(CallbackInfoReturnable<Boolean> callback) {
        PlayerAction.ADVANCEMENT.end();
    }
}
