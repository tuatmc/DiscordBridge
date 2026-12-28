package dev.sugawa.discordnotify.testing;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Short forms for tests of what Java 8 lacks. */
public final class TestValues {
    private TestValues() {}

    public static String repeat(String text, int count) {
        return String.join("", Collections.nCopies(count, text));
    }

    /** more holds further keys and values in turn. */
    @SuppressWarnings("unchecked")
    public static <K, V> Map<K, V> map(K key, V value, Object... more) {
        Map<K, V> map = new HashMap<>();
        map.put(key, value);
        for (int i = 0; i < more.length; i += 2) {
            map.put((K) more[i], (V) more[i + 1]);
        }
        return map;
    }

    public static String read(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    public static Path write(Path file, String text) throws IOException {
        return Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }
}
