package dev.sugawa.discordnotify.neoforge.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import dev.sugawa.discordnotify.config.ConfigItem;
import dev.sugawa.discordnotify.config.ConfigItems;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Writes a corrected config in a TOML format that is easy to edit by hand, in the order of the ConfigItems.
 * The Night Config of the oldest NeoForge has no setting for the format of a string, and loses the order of a table.
 */
final class TomlRenderer {
    private final CommentedConfig config;
    private final StringBuilder output = new StringBuilder();

    private TomlRenderer(CommentedConfig config) {
        this.config = config;
    }

    /** Renders all items with the comments of the config. */
    static String render(CommentedConfig config) {
        TomlRenderer renderer = new TomlRenderer(config);
        renderer.writeItems();
        return renderer.output.toString();
    }

    private void writeItems() {
        List<String> currentTable = List.of();
        for (ConfigItem<?> item : ConfigItems.all()) {
            List<String> path = item.path();
            List<String> table = path.subList(0, path.size() - 1);
            if (!table.equals(currentTable)) {
                startTable(table);
                currentTable = table;
            }
            writeLine(path, path.getLast() + " = " + renderValue(config.get(path)));
        }
    }

    private void startTable(List<String> path) {
        if (!output.isEmpty()) {
            output.append('\n');
        }
        writeLine(path, "[" + String.join(".", path) + "]");
    }

    /** Writes the comment of the path, then the line. */
    private void writeLine(List<String> path, String line) {
        String indent = "  ".repeat(path.size() - 1);
        String comment = config.getComment(path);
        if (comment != null) {
            comment.lines()
                    .forEach(text ->
                            output.append(indent).append('#').append(text).append('\n'));
        }
        output.append(indent).append(line).append('\n');
    }

    /** Prefers a literal string where a basic one would need escapes. */
    private static String renderValue(Object value) {
        if (!(value instanceof String text)) {
            return value.toString();
        }
        if (fitsMultilineLiteral(text)) {
            return "'''\n" + text + "'''";
        }
        return fitsLiteral(text) ? "'" + text + "'" : '"' + escape(text) + '"';
    }

    private static boolean fitsMultilineLiteral(String text) {
        return text.contains("\n")
                && !text.contains("'''")
                && !text.endsWith("'")
                && isPrintable(text.replace("\n", ""));
    }

    private static boolean fitsLiteral(String text) {
        return (text.contains("\"") || text.contains("\\")) && !text.contains("'") && isPrintable(text);
    }

    private static boolean isPrintable(String text) {
        return text.chars().allMatch(character -> character == '\t' || !Character.isISOControl(character));
    }

    private static String escape(String text) {
        return text.chars().mapToObj(TomlRenderer::escape).collect(Collectors.joining());
    }

    private static String escape(int character) {
        return switch (character) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            case '\b' -> "\\b";
            case '\t' -> "\\t";
            case '\n' -> "\\n";
            case '\f' -> "\\f";
            case '\r' -> "\\r";
            default ->
                character < ' ' || character == 0x7F ? "\\u%04X".formatted(character) : Character.toString(character);
        };
    }
}
