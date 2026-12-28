package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** Exactly one eligible symbol occurrence, including its owning declaration. */
public record ResolvedReference(DeclaredSymbol target) implements ReferenceResolution {
    public ResolvedReference {
        Objects.requireNonNull(target, "target");
        if (target.eligibility() != SymbolEligibility.ORDINARY) {
            throw new IllegalArgumentException("Resolved target must be eligible");
        }
    }
}
