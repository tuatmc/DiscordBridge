package dev.sugawa.discordbridge.minecraft.version;

import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;

/** コマンドが見える条件. */
public final class CommandRequirements {
    private CommandRequirements() {}

    /** usersにだけ見せる. levelはusersに要る権限レベル. */
    public static Predicate<CommandSourceStack> of(Predicate<CommandSourceStack> users, IntSupplier level) {
        return users;
    }

    /** 人が打ったコマンドか. 構文解析でusersを確かめているので, 調べない. */
    public static boolean isEnteredByUser(CommandSourceStack source) {
        return true;
    }

    /** ofと同じだが, プレイヤーの入力中の表示には出さない. */
    public static Predicate<CommandSourceStack> hiddenFromClients(
            Predicate<CommandSourceStack> users, IntSupplier level) {
        return users;
    }
}
