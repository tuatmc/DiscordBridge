package dev.sugawa.discordnotify.config.toml;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.IndentStyle;
import com.electronwill.nightconfig.core.io.NewlineStyle;
import com.electronwill.nightconfig.toml.TomlWriter;

/** A TOML format that is easy to edit by hand. */
final class TomlStyle {
    private TomlStyle() {}

    /** Renders the config, followed by endComment, which can be null. */
    static String render(CommentedConfig config, String endComment) {
        String body = createWriter().writeToString(config);
        return endComment == null ? body : body + "\n#" + endComment.replace("\n", "\n#") + "\n";
    }

    private static TomlWriter createWriter() {
        TomlWriter writer = new TomlWriter();
        writer.setIndent(IndentStyle.SPACES_2);
        writer.setNewline(NewlineStyle.UNIX);
        writer.setWriteTableInlinePredicate(table -> false);
        writer.setWriteStringMultilinePredicate(TomlStyle::isMultilineLiteral);
        writer.setWriteStringLiteralPredicate(text -> isMultilineLiteral(text) || isSingleLineLiteral(text));
        return writer;
    }

    private static boolean isMultilineLiteral(String text) {
        return text.contains("\n") && !text.contains("'''") && !text.endsWith("'") && !needsEscape(text);
    }

    private static boolean isSingleLineLiteral(String text) {
        boolean cleanerAsLiteral = text.contains("\"") || text.contains("\\");
        return cleanerAsLiteral && !text.contains("\n") && !text.contains("'") && !needsEscape(text);
    }

    private static boolean needsEscape(String text) {
        return text.chars().anyMatch(c -> Character.isISOControl(c) && c != '\t' && c != '\n');
    }
}
