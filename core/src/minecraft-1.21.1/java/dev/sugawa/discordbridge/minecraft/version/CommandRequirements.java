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

    /** ofと同じだが, プレイヤーの入力中の表示には出さない. */
    public static Predicate<CommandSourceStack> hiddenFromClients(
            Predicate<CommandSourceStack> users, IntSupplier level) {
        return users;
    }
}
