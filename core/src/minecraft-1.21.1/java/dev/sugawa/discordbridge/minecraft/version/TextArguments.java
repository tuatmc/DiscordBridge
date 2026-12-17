package dev.sugawa.discordbridge.minecraft.version;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType.StringType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;

/** コマンドの文字列の引数. */
public final class TextArguments {
    /** 1つの単語. */
    public static final ArgumentType<String> WORD = StringArgumentType.word();

    private TextArguments() {}

    /** 残りの入力の全て. */
    public static ArgumentType<String> rest() {
        return StringArgumentType.greedyString();
    }

    /** restの引数か. */
    public static boolean isRest(ArgumentType<?> type) {
        return type instanceof StringArgumentType text && text.getType() == StringType.GREEDY_PHRASE;
    }

    /** 候補を補完に出す. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return (context, builder) -> SharedSuggestionProvider.suggest(candidates.get(), builder);
    }
}
