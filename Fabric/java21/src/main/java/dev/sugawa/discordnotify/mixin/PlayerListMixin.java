package dev.sugawa.discordnotify.mixin;

import dev.sugawa.discordnotify.fabric.PlayerEvents;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reports joins and leaves. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void discordnotify$fireJoin(
            Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo callback) {
        PlayerEvents.JOIN.invoker().onEvent(player);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void discordnotify$fireLeave(ServerPlayer player, CallbackInfo callback) {
        PlayerEvents.LEAVE.invoker().onEvent(player);
    }
}
