package dev.sugawa.discordbridge.minecraft.version;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.PatternStringArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;

/** コマンドの文字列の引数. */
public final class TextArguments {
    /** 1つの単語. */
    public static final ArgumentType<String> WORD = StringArgument.word();

    /**
     * 残りの入力の全て.
     * ForgeとNeoForgeは, 名前と型の等しい引数を1つにまとめてクライアントに送る.
     * greedyStringでは, helpの補完が, Minecraftの /help の補完の無い引数にまとめられて消える.
     */
    public static final ArgumentType<String> REST =
            new PatternStringArgument(Pattern.compile("(?s).*"), Optional.empty()).toBrigadier();

    private TextArguments() {}

    /** 候補を補完に出す. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return SuggestionProviders.serverOnly(
                (server, context, builder) -> SuggestionContext.suggest(candidates.get(), builder));
    }
}
