package dev.sugawa.discordbridge.minecraft.version;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;

/** コマンドの文字列の引数. */
public final class TextArguments {
    /** 1つの単語. */
    public static final ArgumentType<String> WORD = new OwnArgument(StringArgument.Word.INSTANCE);
    /** 残りの入力の全て. */
    public static final ArgumentType<String> REST = new OwnArgument(StringArgument.Greedy.INSTANCE);

    private TextArguments() {}

    /** 候補を補完に出す. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return SuggestionProviders.serverOnly(
                (server, context, builder) -> SuggestionContext.suggest(candidates.get(), builder));
    }

    /**
     * Minecraftの引数と等しくならない引数.
     * ForgeとNeoForgeは等しい引数を1つにまとめて送るので, 同じ名前の引数がMinecraftにあると補完が消える.
     */
    private static final class OwnArgument implements SerializableArgument.BrigadierWrapper<String> {
        private final StringArgument argument;

        private OwnArgument(StringArgument argument) {
            this.argument = argument;
        }

        @Override
        public SerializableArgument<String> argument() {
            return argument;
        }

        @Override
        public String parse(StringReader reader) throws CommandSyntaxException {
            return argument.parse(reader);
        }
    }
}
