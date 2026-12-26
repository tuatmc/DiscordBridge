package dev.sugawa.discordbridge.language;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Minecraftの言語ファイルの読み込み. */
public final class LanguageFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger("DiscordBridge");
    private static final Pattern NUMBER_FORMAT = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]");

    private LanguageFiles() {}

    /** 言語ファイルを読む. 文字列でない値は飛ばし, バニラと同じく %d と %f は %s にする. */
    public static Map<String, String> parse(InputStream json) throws IOException {
        Map<String, String> translations = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : parseObject(json).entrySet()) {
            if (entry.getValue().isJsonPrimitive()) {
                String text = entry.getValue().getAsString();
                translations.put(entry.getKey(), NUMBER_FORMAT.matcher(text).replaceAll("%$1s"));
            }
        }
        return translations;
    }

    /** 指定した形式で読む. 壊れたJSONを旧形式として解釈し直すことはしない. */
    public static Map<String, String> parse(InputStream input, LanguageFormat format) throws IOException {
        if (format == LanguageFormat.JSON) {
            return parse(input);
        }
        Map<String, String> translations = new HashMap<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
        String line;
        boolean first = true;
        while ((line = reader.readLine()) != null) {
            if (first && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            first = false;
            if (line.isEmpty() || line.charAt(0) == '#') {
                continue;
            }
            int separator = line.indexOf('=');
            if (separator > 0) {
                String text = line.substring(separator + 1);
                translations.put(
                        line.substring(0, separator),
                        NUMBER_FORMAT.matcher(text).replaceAll("%$1s"));
            }
        }
        return translations;
    }

    /** modRoot の assets/(任意)/lang/(languageCode).json をまとめて読む. 無ければ空. 壊れたファイルは飛ばしてログに出す. */
    public static Map<String, String> readAssets(Path modRoot, String languageCode) throws IOException {
        return readAssets(modRoot, languageCode, LanguageFormat.JSON);
    }

    /** 指定した形式のMod翻訳を読む. 旧形式の言語コードは大文字・小文字の両方に対応する. */
    public static Map<String, String> readAssets(Path modRoot, String languageCode, LanguageFormat format)
            throws IOException {
        Map<String, String> translations = new HashMap<>();
        for (Path file : findFiles(modRoot.resolve("assets"), languageCode, format)) {
            try (InputStream json = Files.newInputStream(file)) {
                translations.putAll(parse(json, format));
            } catch (IOException e) {
                LOGGER.warn("Skipped a broken language file: {}", file.toUri(), e);
            }
        }
        return translations;
    }

    private static JsonObject parseObject(InputStream json) throws IOException {
        try {
            JsonElement root = JsonParser.parseReader(new InputStreamReader(json, StandardCharsets.UTF_8));
            if (root.isJsonObject()) {
                return root.getAsJsonObject();
            }
        } catch (JsonParseException e) {
            throw new IOException("Invalid language file", e);
        }
        throw new IOException("Language file is not a JSON object");
    }

    private static List<Path> findFiles(Path assets, String languageCode, LanguageFormat format) throws IOException {
        if (!Files.isDirectory(assets)) {
            return List.of();
        }
        try (Stream<Path> namespaces = Files.list(assets)) {
            List<Path> directories = namespaces
                    .sorted()
                    .map(namespace -> namespace.resolve("lang"))
                    .toList();
            List<Path> files = new ArrayList<>();
            for (Path directory : directories) {
                if (format == LanguageFormat.JSON) {
                    Path file = directory.resolve(format.resourceName(languageCode));
                    if (Files.isRegularFile(file)) {
                        files.add(file);
                    }
                } else if (Files.isDirectory(directory)) {
                    try (Stream<Path> entries = Files.list(directory)) {
                        entries.filter(Files::isRegularFile)
                                .filter(file -> file.getFileName()
                                        .toString()
                                        .equalsIgnoreCase(format.resourceName(languageCode)))
                                .sorted()
                                .forEach(files::add);
                    }
                }
            }
            return files;
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
    }
}
