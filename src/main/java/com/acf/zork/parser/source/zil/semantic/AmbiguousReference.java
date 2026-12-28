package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** All eligible candidates; the immutable index group can be retained by identity. */
public record AmbiguousReference(SymbolCandidates candidates) implements ReferenceResolution {
    public AmbiguousReference {
        Objects.requireNonNull(candidates, "candidates");
        if (candidates.occurrences().size() < 2) {
            throw new IllegalArgumentException("Ambiguity requires multiple distinct occurrences");
        }
    }
}
