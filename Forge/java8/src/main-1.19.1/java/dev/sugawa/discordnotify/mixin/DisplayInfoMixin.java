package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.minecraft.PlayerAction;
import net.minecraft.advancements.DisplayInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Finds the advancement that a player earns. The game asks it whether to announce it. */
@Mixin(DisplayInfo.class)
abstract class DisplayInfoMixin {
    private static final String SHOULD_ANNOUNCE_CHAT = "m_14996_";

    @Inject(method = SHOULD_ANNOUNCE_CHAT, at = @At("HEAD"), remap = false)
    private void discordnotify$completeAdvancement(CallbackInfoReturnable<Boolean> callback) {
        PlayerAction.ADVANCEMENT.complete((DisplayInfo) (Object) this);
    }
}
