package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.fabric.PlayerEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reports earned advancements. */
@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    /** The rewards are given only once, when the advancement is earned. */
    @Inject(
            method = "award",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/advancements/AdvancementRewards;grant(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void discordnotify$fireAdvancement(
            AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> callback) {
        PlayerEvents.ADVANCEMENT.invoker().onAdvancement(player, advancement);
    }
}
