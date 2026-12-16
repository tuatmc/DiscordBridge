package dev.sugawa.discordbridge.minecraft;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType.StringType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * コマンドの形に合わない入力の受け口.
 * Minecraftに任せると, 構文エラーが入力の一部 (トークンを含みうる) をコンソールのログ, RCONの結果, プレイヤーの画面に出す.
 */
final class UnexpectedInput {
    private final Predicate<CommandSourceStack> receiver;

    /** 受け口を使う人の条件を受け取る. ほかの人には見えない. */
    UnexpectedInput(Predicate<CommandSourceStack> receiver) {
        this.receiver = receiver;
    }

    /** nodeとその下の全てに受け口を付ける. */
    void catchUnder(CommandNode<CommandSourceStack> node, Command<CommandSourceStack> response) {
        if (takesAllInput(node)) {
            return;
        }
        node.getChildren().forEach(child -> catchUnder(child, response));
        catchDirectlyUnder(node, response);
    }

    /** nodeの直下だけに受け口を付ける. 引数が既にあれば, トークンはそれで受けられるうえ, 並べると補完を妨げるので付けない. */
    void catchDirectlyUnder(CommandNode<CommandSourceStack> node, Command<CommandSourceStack> response) {
        if (node.getChildren().stream().anyMatch(ArgumentCommandNode.class::isInstance)) {
            return;
        }
        node.addChild(Commands.argument("unexpected", StringArgumentType.greedyString())
                .requires(receiver)
                .executes(response)
                .build());
    }

    private static boolean takesAllInput(CommandNode<CommandSourceStack> node) {
        return node instanceof ArgumentCommandNode<CommandSourceStack, ?> argument
                && argument.getType() instanceof StringArgumentType text
                && text.getType() == StringType.GREEDY_PHRASE;
    }
}
