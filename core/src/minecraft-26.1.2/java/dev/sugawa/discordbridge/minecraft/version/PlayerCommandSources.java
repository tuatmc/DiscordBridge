package dev.sugawa.discordbridge.minecraft.version;

import net.minecraft.commands.CommandSource;
import net.minecraft.server.level.ServerPlayer;

/** プレイヤーが打ったコマンドの, 返事の送り先. */
public final class PlayerCommandSources {
    private PlayerCommandSources() {}

    /** playerが打ったコマンドの, 返事の送り先. */
    public static CommandSource of(ServerPlayer player) {
        return player.commandSource();
    }
}
