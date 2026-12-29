package dev.sugawa.discordnotify.minecraft;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType.StringType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.util.function.Predicate;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;

/**
 * Catches input that does not fit the command. A syntax error of Minecraft would show a part of the input, which can
 * contain the token, in the log, to RCON and to the player.
 */
final class UnexpectedInput {
    private final Predicate<CommandSource> receiver;

    /** Takes the condition for who gets the catcher. Others do not see it. */
    UnexpectedInput(Predicate<CommandSource> receiver) {
        this.receiver = receiver;
    }

    /** Adds the catcher to the node and everything below it. */
    void catchUnder(CommandNode<CommandSource> node, Command<CommandSource> response) {
        if (takesAllInput(node)) {
            return;
        }
        node.getChildren().forEach(child -> catchUnder(child, response));
        catchDirectlyUnder(node, response);
    }

    /**
     * Adds the catcher only to the node. An argument there already catches the token, and two would break completion.
     */
    void catchDirectlyUnder(CommandNode<CommandSource> node, Command<CommandSource> response) {
        if (node.getChildren().stream().anyMatch(ArgumentCommandNode.class::isInstance)) {
            return;
        }
        node.addChild(Commands.argument("unexpected", StringArgumentType.greedyString())
                .requires(receiver)
                .executes(response)
                .build());
    }

    private static boolean takesAllInput(CommandNode<CommandSource> node) {
        if (!(node instanceof ArgumentCommandNode)) {
            return false;
        }
        ArgumentType<?> type = ((ArgumentCommandNode<CommandSource, ?>) node).getType();
        return type instanceof StringArgumentType && ((StringArgumentType) type).getType() == StringType.GREEDY_PHRASE;
    }
}
