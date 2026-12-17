package dev.sugawa.discordbridge.minecraft.version;

import com.mojang.serialization.MapCodec;
import java.util.NoSuchElementException;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBox;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

/** コマンドが見える条件. 構文解析では実行元が分からないので, 権限だけで決める. usersかどうかは実行時に確かめる. */
public final class CommandRequirements {
    private static final int CONSOLE_LEVEL = 4;

    private CommandRequirements() {}

    /** usersにだけ見せる. levelはusersに要る権限レベル. */
    public static Predicate<CommandSourceStack> of(Predicate<CommandSourceStack> users, IntSupplier level) {
        return Commands.hasPermission(new Check(permissions -> hasLevel(permissions, level)));
    }

    /** ofと同じだが, プレイヤーの入力中の表示には出さない. */
    public static Predicate<CommandSourceStack> hiddenFromClients(
            Predicate<CommandSourceStack> users, IntSupplier level) {
        return Commands.hasPermission(
                new Check(permissions -> hasLevel(permissions, level) && isParsingForExecution()));
    }

    /** 人が打ったコマンドか. コマンドブロック, 看板, functionは, executeでプレイヤーを実行元にしても偽. */
    public static boolean isEnteredByUser(CommandSourceStack source) {
        return !source.isSilent() && (PermissionLevels.has(source, CONSOLE_LEVEL) || isSentByPlayer(source));
    }

    /** withSourceは, 返事の送り先が同じなら自分自身を返す. */
    private static boolean isSentByPlayer(CommandSourceStack source) {
        return source.getServer().getPlayerList().getPlayers().stream()
                .anyMatch(player -> source.withSource(player.commandSource()) == source);
    }

    private static boolean hasLevel(PermissionSet permissions, IntSupplier level) {
        return permissions.hasPermission(new Permission.HasCommandLevel(PermissionLevel.byId(level.getAsInt())));
    }

    private static boolean isParsingForExecution() {
        try {
            return !(CommandBox.grabParseContext() instanceof SuggestionContext);
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private record Check(Predicate<PermissionSet> condition) implements PermissionCheck {
        @Override
        public boolean check(PermissionSet permissions) {
            return condition.test(permissions);
        }

        @Override
        public MapCodec<Check> codec() {
            return MapCodec.unit(this);
        }
    }
}
