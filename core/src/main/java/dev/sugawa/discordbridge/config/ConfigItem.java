package dev.sugawa.discordbridge.config;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Configの項目の定義. commentは無ければ空文字. */
public record ConfigItem<T>(List<String> path, Class<T> type, T defaultValue, String comment, Predicate<T> validator) {
    /** ファイルから読んだ値をこの項目に使えるか. */
    public boolean accepts(Object value) {
        return convert(value).isPresent();
    }

    /** 使える値なら項目の型にして返す. */
    Optional<T> convert(Object value) {
        Object candidate = type == Integer.class ? narrowToInteger(value) : value;
        return type.isInstance(candidate) ? Optional.of(type.cast(candidate)).filter(validator) : Optional.empty();
    }

    private static Object narrowToInteger(Object value) {
        return value instanceof Long number && number.intValue() == number ? Integer.valueOf(number.intValue()) : value;
    }
}
