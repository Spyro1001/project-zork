package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** A completed analysis of an occurrence, not a mutable pending state. */
public record ReferenceAnalysis(SymbolReference reference, ReferenceResolution resolution) {
    public ReferenceAnalysis {
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(resolution, "resolution");
        if (!(resolution instanceof ReviewRequiredReference)) {
            var key = reference.key().orElseThrow(() ->
                    new IllegalArgumentException("Ordinary resolution requires an exact name"));
            if (!(reference.expression() instanceof SymbolicExpression)) {
                throw new IllegalArgumentException("Ordinary resolution requires symbolic expression syntax");
            }
            if (resolution instanceof ResolvedReference resolved && !key.equals(resolved.target().key())) {
                throw new IllegalArgumentException("Target key differs from reference");
            }
            if (resolution instanceof AmbiguousReference ambiguous && !key.equals(ambiguous.candidates().key())) {
                throw new IllegalArgumentException("Candidate key differs from reference");
            }
        }
    }
}
