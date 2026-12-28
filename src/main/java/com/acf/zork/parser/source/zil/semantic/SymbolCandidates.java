package com.acf.zork.parser.source.zil.semantic;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Nonempty immutable candidate group. Ambiguous references can share this
 * exact group with the index; no candidate-list copy per reference is needed. */
public record SymbolCandidates(SymbolKey key, List<DeclaredSymbol> occurrences) {
    public SymbolCandidates {
        Objects.requireNonNull(key, "key");
        occurrences = List.copyOf(occurrences);
        if (occurrences.isEmpty()) throw new IllegalArgumentException("Empty candidate group");
        var seen = new HashSet<SourceProvenance>();
        for (var occurrence : occurrences) {
            if (!key.equals(occurrence.key()) || occurrence.eligibility() != SymbolEligibility.ORDINARY) {
                throw new IllegalArgumentException("Candidate must be eligible for this key");
            }
            if (!seen.add(occurrence.provenance())) {
                throw new IllegalArgumentException("Duplicate symbol occurrence in candidate group");
            }
        }
    }
}
