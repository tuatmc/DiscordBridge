package dev.sugawa.discordnotify.minecraft;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;

/**
 * Takes the rest of the input. Minecraft looks for ambiguous nodes after the mods added theirs, and would log a warning
 * for every word next to this one.
 */
final class UnexpectedInputNode extends ArgumentCommandNode<CommandSourceStack, String> {
    /** Takes the condition for who sees the node, and what it does. */
    UnexpectedInputNode(Predicate<CommandSourceStack> receiver, Command<CommandSourceStack> response) {
        super("unexpected", StringArgumentType.greedyString(), response, receiver, null, null, false, null);
    }

    /** Only the search for ambiguous nodes asks this. The words next to this node always win. */
    @Override
    public boolean isValidInput(String input) {
        return false;
    }
}
