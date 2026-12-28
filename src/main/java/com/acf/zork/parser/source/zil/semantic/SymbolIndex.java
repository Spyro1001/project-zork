package com.acf.zork.parser.source.zil.semantic;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Duplicate-preserving index supplied in encounter order. All candidate
 * groups are already immutable; no source analysis or lookups are performed
 * at construction beyond checking local key consistency. */
public record SymbolIndex(Map<SymbolKey, SymbolCandidates> entries) {
    public SymbolIndex {
        Objects.requireNonNull(entries, "entries");
        var snapshot = new LinkedHashMap<SymbolKey, SymbolCandidates>();
        entries.forEach((key, candidates) -> {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(candidates, "candidates");
            if (!key.equals(candidates.key())) {
                throw new IllegalArgumentException("Index key differs from candidate group");
            }
            snapshot.put(key, candidates);
        });
        entries = Collections.unmodifiableMap(snapshot);
    }

    public Optional<SymbolCandidates> group(SymbolKey key) {
        return Optional.ofNullable(entries.get(Objects.requireNonNull(key, "key")));
    }

    public List<DeclaredSymbol> lookup(SymbolKey key) {
        return group(key).map(SymbolCandidates::occurrences).orElseGet(List::of);
    }

    // Unlike Map.equals, index value equality includes its observable key order.
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof SymbolIndex index
                && entries.equals(index.entries)
                && List.copyOf(entries.keySet()).equals(List.copyOf(index.entries.keySet()));
    }

    @Override
    public int hashCode() {
        return Objects.hash(entries, List.copyOf(entries.keySet()));
    }
}
