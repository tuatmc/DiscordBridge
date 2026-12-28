package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.fabric.PlayerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports joins and leaves. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    /** Changes nothing. Unlike Inject, it takes only the player, because the other parameters change in 1.20.2. */
    @ModifyVariable(method = "placeNewPlayer", at = @At("RETURN"), argsOnly = true)
    private ServerPlayer discordnotify$fireJoin(ServerPlayer player) {
        PlayerEvents.JOIN.invoker().onEvent(player);
        return player;
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void discordnotify$fireLeave(ServerPlayer player, CallbackInfo callback) {
        PlayerEvents.LEAVE.invoker().onEvent(player);
    }
}
