package dev.sugawa.discordbridge.fabric.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.io.ParsingMode;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.electronwill.nightconfig.toml.TomlParser;
import dev.sugawa.discordbridge.config.ConfigItem;
import dev.sugawa.discordbridge.config.ConfigItems;
import java.io.LineNumberReader;
import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.List;

/** tomlの内容. 項目の順序とコメントを保つ. */
final class TomlDocument {
    private static final String BYTE_ORDER_MARK = "﻿";

    /** Night Configは最後の項目より後のコメントを捨てるので, 読む間だけ末尾に足して受け取るテーブル. */
    private static final String END_TABLE = "discordbridge-end-of-file";

    private final CommentedConfig config;
    private final String endComment;

    private TomlDocument(CommentedConfig config, String endComment) {
        this.config = config;
        this.endComment = endComment;
    }

    /** 文字列から読む. 改行はLFに揃える. */
    static TomlDocument parse(String text) throws InvalidTomlException {
        String content = text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text;
        CommentedConfig config = parseConfig(content);
        String endComment = config.removeComment(END_TABLE);
        config.remove(END_TABLE);
        requireTables(config);
        return new TomlDocument(config, endComment);
    }

    private static CommentedConfig parseConfig(String content) throws InvalidTomlException {
        CommentedConfig config = TomlFormat.newConfig(LinkedHashMap::new);
        LineNumberReader reader = new LineNumberReader(new StringReader(content + "\n[" + END_TABLE + "]\n"));
        try {
            new TomlParser().parse(reader, config, ParsingMode.REPLACE);
            return config;
        } catch (RuntimeException e) {
            long line = Math.min(reader.getLineNumber() + 1, content.lines().count());
            throw new InvalidTomlException("invalid TOML near line " + line);
        }
    }

    private static void requireTables(CommentedConfig config) throws InvalidTomlException {
        for (ConfigItem<?> item : ConfigItems.all()) {
            for (int depth = 1; depth < item.path().size(); depth++) {
                List<String> table = item.path().subList(0, depth);
                Object value = config.get(table);
                if (value != null && !(value instanceof Config)) {
                    throw new InvalidTomlException(String.join(".", table) + " must be a table");
                }
            }
        }
    }

    /** 項目が1つも無いか. */
    boolean isEmpty() {
        return config.isEmpty();
    }

    /** 値. 無ければnull. */
    Object get(List<String> path) {
        return config.get(path);
    }

    /** 値を置く. 無かった項目とテーブルには説明を付ける. */
    void put(ConfigItem<?> item, Object value) {
        List<String> table = item.path().subList(0, item.path().size() - 1);
        boolean newTable = !config.contains(table);
        boolean newItem = !config.contains(item.path());
        config.set(item.path(), value);
        if (newTable) {
            describe(table, ConfigItems.sectionComments().getOrDefault(table, ""));
        }
        if (newItem) {
            describe(item.path(), item.comment());
        }
    }

    private void describe(List<String> path, String comment) {
        if (!comment.isEmpty()) {
            config.setComment(path, " " + comment);
        }
    }

    /** tomlの文字列にする. */
    String render() {
        return TomlStyle.render(config, endComment);
    }
}
