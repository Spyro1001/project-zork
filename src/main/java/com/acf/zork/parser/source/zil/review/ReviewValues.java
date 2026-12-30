package com.acf.zork.parser.source.zil.review;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Structural model helpers, not discovery or evaluation. */
final class ReviewValues {
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:-]*");
    private static final Pattern VERSION = Pattern.compile("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)");
    private ReviewValues() {}

    static String nonblank(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return value;
    }

    static String identifier(String value, String field) {
        if (!ID.matcher(nonblank(value, field)).matches()) {
            throw new IllegalArgumentException("Invalid stable identifier: " + field);
        }
        return value;
    }

    static String version(String value) {
        if (!VERSION.matcher(nonblank(value, "version")).matches()) {
            throw new IllegalArgumentException("Expected stable major.minor.patch version");
        }
        return value;
    }

    static <T, K> Map<K, T> index(List<T> values, Function<T, K> key) {
        Map<K, T> result = new HashMap<>();
        for (T value : values) {
            if (result.putIfAbsent(key.apply(value), value) != null) {
                throw new IllegalArgumentException("Duplicate model identity");
            }
        }
        return result;
    }

    static <T, K> List<T> ordered(List<T> values, Function<T, K> key, Comparator<T> order) {
        var copy = List.copyOf(values);
        index(copy, key);
        return copy.stream().sorted(order).toList();
    }

    static <T extends Comparable<? super T>> List<T> ordered(List<T> values) {
        return ordered(values, Function.identity(), Comparator.naturalOrder());
    }

    static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
