package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** Immutable pass-local and analysis-wide deterministic allowances.
 * Traversal units are charged by each pass's existing span-length rule;
 * a unit may be charged again when a subsequent pass revisits that span.
 * Diagnostics count new ordinary semantic findings only; one terminal
 * resource-limit finding is reserved outside the allowance. */
public record SemanticAnalysisLimits(DeclarationLimits declarations, PropertyLimits properties,
                                     ReferenceLimits references, long maxTraversalUnits, int maxDiagnostics) {
    public static final SemanticAnalysisLimits DEFAULT = new SemanticAnalysisLimits(
            DeclarationLimits.DEFAULT, PropertyLimits.DEFAULT, ReferenceLimits.DEFAULT,
            DeclarationLimits.DEFAULT.maxTraversalUnits() + PropertyLimits.DEFAULT.maxTraversalUnits()
                    + ReferenceLimits.DEFAULT.maxTraversalUnits(), 32_768);

    public SemanticAnalysisLimits {
        Objects.requireNonNull(declarations, "declarations");
        Objects.requireNonNull(properties, "properties");
        Objects.requireNonNull(references, "references");
        if (maxTraversalUnits < 0 || maxDiagnostics < 0) {
            throw new IllegalArgumentException("Analysis-wide limits must be nonnegative");
        }
    }
}
