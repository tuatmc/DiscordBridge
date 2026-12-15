package dev.sugawa.discordbridge.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.concurrent.SynchronizedConfig;
import com.electronwill.nightconfig.core.io.IndentStyle;
import com.electronwill.nightconfig.core.io.NewlineStyle;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.Reader;
import java.util.LinkedHashMap;

/** tomlの文字列とConfigの変換. 項目の順序を保つ. */
final class TomlText {
    private static final String MULTILINE_QUOTE = "'''";

    private TomlText() {}

    /** 項目の順序を保つ空のConfig. */
    static SynchronizedConfig emptyConfig() {
        return new SynchronizedConfig(TomlFormat.instance(), LinkedHashMap::new);
    }

    /** NeoForgeの標準と同じ方法で読む. 読めなければNight Configの例外を投げ, その文はファイルの中身を含みうる. */
    static CommentedConfig parse(Reader reader) {
        SynchronizedConfig config = emptyConfig();
        config.bulkCommentedUpdate(view -> {
            new TomlParser().parse(reader, view, ParsingMode.REPLACE);
        });
        return config;
    }

    /** tomlにする. */
    static String format(CommentedConfig config) {
        TomlWriter writer = new TomlWriter();
        writer.setIndent(IndentStyle.SPACES_2);
        writer.setNewline(NewlineStyle.UNIX);
        writer.setWriteStringMultilinePredicate(TomlText::fitsMultilineLiteral);
        writer.setWriteStringLiteralPredicate(text -> fitsMultilineLiteral(text) || fitsLiteral(text));
        return removeExtraQuote(writer.writeToString(config));
    }

    /** Night Config 3.8.3は複数行の文字列を引用符4つで閉じ, 読み直すと値の末尾に引用符が増える. */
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
