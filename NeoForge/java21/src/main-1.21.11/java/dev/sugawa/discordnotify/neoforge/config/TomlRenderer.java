package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.IndentStyle;
import com.electronwill.nightconfig.core.io.NewlineStyle;
import com.electronwill.nightconfig.toml.TomlWriter;

/** Writes a corrected config in a TOML format that is easy to edit by hand. */
final class TomlRenderer {
    private static final String MULTILINE_QUOTE = "'''";

    private TomlRenderer() {}

    /** Renders the items and comments of the config. */
    static String render(CommentedConfig config) {
        TomlWriter writer = new TomlWriter();
        writer.setIndent(IndentStyle.SPACES_2);
        writer.setNewline(NewlineStyle.UNIX);
        writer.setWriteStringMultilinePredicate(TomlRenderer::fitsMultilineLiteral);
        writer.setWriteStringLiteralPredicate(text -> fitsMultilineLiteral(text) || fitsLiteral(text));
        return removeExtraQuote(writer.writeToString(config));
    }

    /** Night Config 3.8.3 ends a multiline string with four quotes, which adds one to the value when it is read. */
    private static String removeExtraQuote(String toml) {
        return toml.replace(MULTILINE_QUOTE + "'\n", MULTILINE_QUOTE + "\n");
    }

    private static boolean fitsMultilineLiteral(String text) {
        return text.contains("\n")
                && !text.contains(MULTILINE_QUOTE)
                && !text.endsWith("'")
                && isPrintable(text.replace("\n", ""));
    }

    private static boolean fitsLiteral(String text) {
        return (text.contains("\"") || text.contains("\\")) && !text.contains("'") && isPrintable(text);
    }

    private static boolean isPrintable(String text) {
        return text.chars().allMatch(character -> character == '\t' || !Character.isISOControl(character));
    }
}
