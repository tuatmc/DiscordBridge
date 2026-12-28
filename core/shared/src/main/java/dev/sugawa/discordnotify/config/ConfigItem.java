package dev.sugawa.discordnotify.config;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** An item of the config. */
public final class ConfigItem<T> {
    private final List<String> path;
    private final Class<T> type;
    private final T defaultValue;
    private final String comment;
    private final Predicate<T> validator;

    /** comment is empty if there is none. */
    public ConfigItem(List<String> path, Class<T> type, T defaultValue, String comment, Predicate<T> validator) {
        this.path = path;
        this.type = type;
        this.defaultValue = defaultValue;
        this.comment = comment;
        this.validator = validator;
    }

    /** The tables and the key. */
    public List<String> path() {
        return path;
    }

    /** The type of the value. */
    public Class<T> type() {
        return type;
    }

    /** The default value. */
    public T defaultValue() {
        return defaultValue;
    }

    /** The comment in the file. */
    public String comment() {
        return comment;
    }

    /** Accepts the valid values. */
    public Predicate<T> validator() {
        return validator;
    }

    /** Can a value from the file be used? */
    public boolean accepts(Object value) {
        return convert(value).isPresent();
    }

    /** The value with the type of the item, if it can be used. */
    Optional<T> convert(Object value) {
        Object candidate = type == Integer.class ? narrowToInteger(value) : value;
        return type.isInstance(candidate) ? Optional.of(type.cast(candidate)).filter(validator) : Optional.empty();
    }

    private static Object narrowToInteger(Object value) {
        if (!(value instanceof Long)) {
            return value;
        }
        Long number = (Long) value;
        return number.intValue() == number ? (Object) number.intValue() : value;
    }
}
