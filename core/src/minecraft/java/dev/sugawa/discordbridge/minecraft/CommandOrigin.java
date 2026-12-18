package dev.sugawa.discordbridge.minecraft;

import dev.sugawa.discordbridge.minecraft.version.PermissionLevels;
import dev.sugawa.discordbridge.minecraft.version.PlayerCommandSources;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;

/** コマンドを誰が打ったかの判定. executeで実行元を変えても, 打った人は変わらない. */
final class CommandOrigin {
    private static final int CONSOLE_LEVEL = 4;

    private CommandOrigin() {}

    /** 人が打ったコマンドか. コマンドブロック, 看板, functionは, executeでプレイヤーを実行元にしても偽. */
    static boolean isEnteredByUser(CommandSourceStack source) {
        return !isInFunction(source) && (PermissionLevels.has(source, CONSOLE_LEVEL) || isSentByPlayer(source));
    }

    /**
     * functionは返事を止めて動く. debug functionだけは, 返事を止められない送り先に替えて動く.
     * withSuppressedOutputは, どちらでも自分自身を返す.
     */
    private static boolean isInFunction(CommandSourceStack source) {
        return source.withSuppressedOutput() == source;
    }

    /**
     * withSourceは, 返事の送り先が同じなら自分自身を返す.
     * 参加と復活では, プレイヤーの一覧に入る前にコマンドの一覧が送られるので, 実行元のプレイヤーも調べる.
     */
    private static boolean isSentByPlayer(CommandSourceStack source) {
        return Stream.concat(
                        Stream.ofNullable(source.getPlayer()), source.getServer().getPlayerList().getPlayers().stream())
                .anyMatch(player -> source.withSource(PlayerCommandSources.of(player)) == source);
    }
}
