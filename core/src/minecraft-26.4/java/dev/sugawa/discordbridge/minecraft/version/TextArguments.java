package dev.sugawa.discordbridge.minecraft.version;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;

/** コマンドの文字列の引数. */
public final class TextArguments {
    /** 1つの単語. */
    public static final ArgumentType<String> WORD = StringArgument.word();
    /** 残りの入力の全て. */
    public static final ArgumentType<String> REST = StringArgument.greedyString();

    private TextArguments() {}

    /** 候補を補完に出す. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return SuggestionProviders.serverOnly(
                (server, context, builder) -> SuggestionContext.suggest(candidates.get(), builder));
    }
}
