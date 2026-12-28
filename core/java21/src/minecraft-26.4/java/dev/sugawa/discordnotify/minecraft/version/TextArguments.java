package dev.sugawa.discordnotify.minecraft.version;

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

/** Text arguments of commands. */
public final class TextArguments {
    /** One word. */
    public static final ArgumentType<String> WORD = StringArgument.word();

    private TextArguments() {}

    /**
     * All the rest of the input. Every call makes an argument that equals no other one. Forge and NeoForge send nodes
     * with the same name, type and children as one, so greedyString would mix up the nodes of different commands.
     */
    public static ArgumentType<String> rest() {
        return new PatternStringArgument(Pattern.compile("(?s).*"), Optional.empty()).toBrigadier();
    }

    /** Is it an argument from rest? */
    public static boolean isRest(ArgumentType<?> type) {
        return type instanceof SerializableArgument.BrigadierWrapper<?> wrapper
                && wrapper.argument() instanceof PatternStringArgument;
    }

    /** Suggests the candidates. */
    public static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> candidates) {
        return SuggestionProviders.serverOnly(
                (server, context, builder) -> SuggestionContext.suggest(candidates.get(), builder));
    }
}
