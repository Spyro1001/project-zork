package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.*;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;

import static com.acf.zork.parser.source.zil.export.ArtifactLimitException.Limit.*;

/** Explicit, bounded value checks. No producer logic or codec. */
final class ArtifactValues {
    private ArtifactValues() {}
    static void require(boolean valid, String message) {
        if (!valid) throw new IllegalArgumentException(message);
    }
    static String text(String value) {
        Objects.requireNonNull(value);
        cap(value.length(), ArtifactModelLimits.DEFAULT.maxStringUnits(), STRING);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isHighSurrogate(c)) {
                require(i + 1 < value.length() && Character.isLowSurrogate(value.charAt(++i)),
                        "Unpaired surrogate in artifact text");
            } else require(!Character.isLowSurrogate(c), "Unpaired surrogate in artifact text");
        }
        return value;
    }
    private static final Pattern TAG = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.:-]*");
    static String tag(String value) {
        require(TAG.matcher(text(value)).matches(), "Invalid typed artifact identifier");
        return value;
    }
    static void id(String value, String prefix) {
        require(value != null && value.length() == prefix.length() + 64
                && value.startsWith(prefix) && value.substring(prefix.length()).matches("[0-9a-f]{64}"),
                "Invalid artifact identity");
    }
    static void path(SourcePath path) { text(Objects.requireNonNull(path).value()); }
    static void cap(long count, long limit, ArtifactLimitException.Limit kind) {
        if (count < 0 || count > limit) throw new ArtifactLimitException(kind);
    }
    static <T> List<T> copy(List<T> values) {
        Objects.requireNonNull(values);
        cap(values.size(), ArtifactModelLimits.DEFAULT.maxRecords(), RECORDS);
        return List.copyOf(values);
    }
    static <T> Map<T, T> unique(List<T> values) {
        return index(values, Function.identity());
    }
    static <K, V> Map<K, V> index(List<V> values, Function<V, K> key) {
        Map<K,V> result = new HashMap<>();
        for (V value : values)
            require(result.putIfAbsent(key.apply(value), value) == null, "Duplicate artifact identity");
        return result;
    }
    static <T,K> List<T> sortedUnique(List<T> values, Function<T,K> key, Comparator<T> order) {
        var copy = copy(values);
        index(copy, key);
        return copy.stream().sorted(order).toList();
    }
    static <T extends Comparable<? super T>> List<T> sortedUnique(List<T> values) {
        return sortedUnique(values, Function.identity(), Comparator.naturalOrder());
    }
    static List<SourcePath> paths(List<SourcePath> values, boolean ordered) {
        var copy = copy(values); unique(copy); copy.forEach(ArtifactValues::path);
        return ordered ? copy : copy.stream().sorted(Comparator.comparing(SourcePath::value)).toList();
    }
    static void span(SourceSpan span) { path(Objects.requireNonNull(span).sourcePath()); }
    static ArtifactLocation.SpanLocation occurrence(ArtifactLocation location) {
        require(location instanceof ArtifactLocation.SpanLocation, "Original occurrence required");
        var span = (ArtifactLocation.SpanLocation) location;
        require(span.expressionIndex().isPresent() && span.span().length() > 0,
                "Original nonempty expression occurrence required");
        return span;
    }
    static Comparator<ArtifactLocation> locationOrder(List<SourcePath> reachable) {
        Map<SourcePath,Integer> ranks = new HashMap<>();
        for (var p : reachable) ranks.put(p, ranks.size());
        return Comparator
                .comparingInt((ArtifactLocation x) -> x.path().map(p -> ranks.getOrDefault(p, Integer.MAX_VALUE - 1)).orElse(Integer.MAX_VALUE))
                .thenComparing(x -> x.path().map(SourcePath::value).orElse(""))
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.span().start().offset() : -1)
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.span().end().offset() : -1)
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.expressionIndex().orElse(-1) : -1)
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.span().start().line() : -1)
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.span().start().column() : -1)
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.span().end().line() : -1)
                .thenComparingInt(x -> x instanceof ArtifactLocation.SpanLocation s ? s.span().end().column() : -1);
    }

    /** Invocation-local logical accounting. Sort reservation depends only on
     * population size, not on TimSort comparisons or input permutation. */
    static final class Budget {
        private final ArtifactModelLimits limits;
        private long records, links, strings, work;
        Budget(ArtifactModelLimits limits) { this.limits = Objects.requireNonNull(limits); }
        void records(long count) {
            cap(count, limits.maxRecords() - records, RECORDS); records += count; work(count);
        }
        void links(long count) {
            cap(count, limits.maxLinks() - links, LINKS); links += count; work(count);
        }
        void work(long count) { cap(count, limits.maxWorkUnits() - work, WORK); work += count; }
        void string(String value) {
            cap(value.length(), limits.maxStringUnits(), STRING);
            cap(value.length(), limits.maxTotalStringUnits() - strings, TOTAL_STRINGS);
            strings += value.length();
        }
        void path(SourcePath path) { string(path.value()); }
        void location(ArtifactLocation location) {
            records(1); location.path().ifPresent(this::path);
            if (location instanceof ArtifactLocation.UnavailableLocation u) string(u.reason().name());
        }
        void sort(int n) {
            int levels = n <= 1 ? 0 : 32 - Integer.numberOfLeadingZeros(n - 1);
            work((long)n * (levels + 1));
        }
        void origins(int n) { cap(n, limits.maxOrigins(), ORIGINS); }
        void manifest(int n) { cap(n, limits.maxManifestEntries(), MANIFEST_ENTRIES); }
        void nodes(int n) { cap(n, limits.maxNodes(), NODES); }
        void relationships(int n) { cap(n, limits.maxRelationships(), RELATIONSHIPS); }
    }
}
