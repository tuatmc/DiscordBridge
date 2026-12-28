package dev.sugawa.discordnotify.minecraft.version;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType.StringType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;

/** Text arguments of commands. */
public final class TextArguments {
    /** One word. */
    public static final ArgumentType<String> WORD = StringArgumentType.word();

    private TextArguments() {}

    /** All the rest of the input. */
    public static ArgumentType<String> rest() {
        return StringArgumentType.greedyString();
    }

    /** Is it an argument from rest? */
    public static boolean isRest(ArgumentType<?> type) {
        return type instanceof StringArgumentType text && text.getType() == StringType.GREEDY_PHRASE;
    }

    /** Suggests the candidates. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return (context, builder) -> SharedSuggestionProvider.suggest(candidates.get(), builder);
    }
}
