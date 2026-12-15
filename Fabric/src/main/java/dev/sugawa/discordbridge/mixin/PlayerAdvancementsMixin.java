package dev.sugawa.discordbridge.mixin;

import dev.sugawa.discordbridge.fabric.PlayerEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 進捗の達成を伝える. */
@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    /** 報酬は, 達成したときに1回だけ与えられる. */
    @Inject(
            method = "award",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/advancements/AdvancementRewards;grant(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void discordbridge$fireAdvancement(
            AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> callback) {
        PlayerEvents.ADVANCEMENT.invoker().onAdvancement(player, advancement);
    }
}
