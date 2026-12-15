package dev.sugawa.discordbridge.forge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.io.IndentStyle;
import com.electronwill.nightconfig.core.io.NewlineStyle;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlWriter;
import dev.sugawa.discordbridge.config.ConfigException;
import java.io.LineNumberReader;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.LinkedHashMap;

/** tomlの文字列とConfigの変換. */
final class TomlText {
    private TomlText() {}

    /** 順序を保って読む. 例外の文にトークンが入りうるので, 読めなければ行番号だけを伝える. */
    static TomlDocument parse(String text, Path source) throws ConfigException {
        CommentedConfig config = TomlFormat.newConfig(LinkedHashMap::new);
        LineNumberReader reader = new LineNumberReader(new StringReader(text.replace("\r\n", "\n")));
        try {
            TomlFormat.instance().createParser().parse(reader, config, ParsingMode.REPLACE);
            return new TomlDocument(config, endsWithComment(text));
        } catch (RuntimeException e) {
            int line = reader.getLineNumber() + 1;
            throw new ConfigException(source + " is not valid TOML (near line " + line + ")", null);
        }
    }

    private static boolean endsWithComment(String text) {
        String content = text.stripTrailing();
        return content.substring(content.lastIndexOf('\n') + 1).stripLeading().startsWith("#");
    }

    /** 複数行の文字列は, できるだけエスケープの要らない '''で書く. */
    static String format(CommentedConfig config) {
        TomlWriter writer = TomlFormat.instance().createWriter();
        writer.setIndent(IndentStyle.SPACES_2);
        writer.setNewline(NewlineStyle.UNIX);
        writer.setWriteStringMultilinePredicate(TomlText::fitsMultiline);
        writer.setWriteStringLiteralPredicate(TomlText::fitsMultilineLiteral);
        StringWriter output = new ClosingQuotesFixer();
        writer.write(config, output);
        return output.toString();
    }

    private static boolean fitsMultiline(String value) {
        return value.contains("\n") && !value.contains("\r") && !value.contains("\"\"\"");
    }

    private static boolean fitsMultilineLiteral(String value) {
        return fitsMultiline(value)
                && !value.contains("'''")
                && !value.endsWith("'")
                && value.chars().noneMatch(TomlText::needsEscape);
    }

    private static boolean needsEscape(int character) {
        return Character.isISOControl(character) && character != '\n' && character != '\t';
    }

    /** Night Config 3.7.4は '''の文字列を4つの引用符で閉じ, 値が変わるので, 3つに直す. */
    private static final class ClosingQuotesFixer extends StringWriter {
        @Override
        public void write(String text, int offset, int length) {
            String part = text.substring(offset, offset + length);
            super.write(part.equals("''''") ? "'''" : part);
        }
    }
}
