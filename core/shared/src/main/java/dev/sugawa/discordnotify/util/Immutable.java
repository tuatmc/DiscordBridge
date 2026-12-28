package dev.sugawa.discordnotify.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Creates collections that cannot be changed. */
public final class Immutable {
    private Immutable() {}

    /** A list in the given order. */
    @SafeVarargs
    @SuppressWarnings("varargs")
    public static <T> List<T> list(T... items) {
        return copy(Arrays.asList(items));
    }

    /** A set of the given items. */
    @SafeVarargs
    @SuppressWarnings("varargs")
    public static <T> Set<T> set(T... items) {
        return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(items)));
    }

    /** A map of two entries. */
    public static <K, V> Map<K, V> map(K key1, V value1, K key2, V value2) {
        Map<K, V> map = new HashMap<>();
        map.put(key1, value1);
        map.put(key2, value2);
        return Collections.unmodifiableMap(map);
    }

    /** A copy as a list. */
    public static <T> List<T> copy(Collection<? extends T> items) {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    /** A copy of a map. */
    public static <K, V> Map<K, V> copy(Map<? extends K, ? extends V> map) {
        return Collections.unmodifiableMap(new HashMap<>(map));
    }
}
