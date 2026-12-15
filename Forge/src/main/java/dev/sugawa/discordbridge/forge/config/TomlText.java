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
    private static final String BYTE_ORDER_MARK = "﻿";

    /** Night Configは最後の項目より後のコメントを捨てるので, 読む間だけ末尾に足して受け取るテーブル. */
    private static final String END_TABLE = "discordbridge-end-of-file";

    private TomlText() {}

    /** 順序を保って読む. 例外の文にトークンが入りうるので, 読めなければ行番号だけを伝える. */
    static TomlDocument parse(String text, Path source) throws ConfigException {
        String content = normalize(text);
        CommentedConfig config = TomlFormat.newConfig(LinkedHashMap::new);
        LineNumberReader reader = new LineNumberReader(new StringReader(content + "[" + END_TABLE + "]\n"));
        try {
            TomlFormat.instance().createParser().parse(reader, config, ParsingMode.REPLACE);
            boolean endsWithComment = config.removeComment(END_TABLE) != null;
            config.remove(END_TABLE);
            return new TomlDocument(config, endsWithComment);
        } catch (RuntimeException e) {
            long line = Math.min(reader.getLineNumber() + 1, content.lines().count());
            throw new ConfigException("Cannot read " + source + ": invalid TOML near line " + line, null);
        }
    }

    private static String normalize(String text) {
        String content = text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text;
        return content.replace("\r\n", "\n") + "\n";
    }

    /** 人が編集しやすい書式で書く. 引用符を含む文字列は, できるだけエスケープの要らない書き方にする. */
    static String format(CommentedConfig config) {
        TomlWriter writer = TomlFormat.instance().createWriter();
        writer.setIndent(IndentStyle.SPACES_2);
        writer.setNewline(NewlineStyle.UNIX);
        writer.setWriteStringMultilinePredicate(TomlText::isMultilineLiteral);
        writer.setWriteStringLiteralPredicate(text -> isMultilineLiteral(text) || isSingleLineLiteral(text));
        StringWriter output = new ClosingQuotesFixer();
        writer.write(config, output);
        return output.toString();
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

    /** Night Config 3.7.4は '''の文字列を4つの引用符で閉じ, 値が変わるので, 3つに直す. */
    private static final class ClosingQuotesFixer extends StringWriter {
        @Override
        public void write(String text, int offset, int length) {
            String part = text.substring(offset, offset + length);
            super.write(part.equals("''''") ? "'''" : part);
        }
    }
}
