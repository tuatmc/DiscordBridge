package dev.sugawa.discordbridge.minecraft.version;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.PatternStringArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;

/** コマンドの文字列の引数. */
public final class TextArguments {
    /** 1つの単語. */
    public static final ArgumentType<String> WORD = StringArgument.word();

    private TextArguments() {}

    /**
     * 残りの入力の全て. 毎回, ほかのどれとも等しくない引数を作る.
     * ForgeとNeoForgeは, 名前と型と子の等しい節を1つにまとめてクライアントに送るので,
     * greedyStringでは, 別のコマンドの節と入れ替わり, 補完や使い方の表示が変わる.
     */
    public static ArgumentType<String> rest() {
        return new PatternStringArgument(Pattern.compile("(?s).*"), Optional.empty()).toBrigadier();
    }

    /** restの引数か. */
    public static boolean isRest(ArgumentType<?> type) {
        return type instanceof SerializableArgument.BrigadierWrapper<?> wrapper
                && wrapper.argument() instanceof PatternStringArgument;
    }

    /** 候補を補完に出す. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return SuggestionProviders.serverOnly(
                (server, context, builder) -> SuggestionContext.suggest(candidates.get(), builder));
    }
}
