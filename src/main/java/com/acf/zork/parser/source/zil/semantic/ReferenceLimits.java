package com.acf.zork.parser.source.zil.semantic;

/** Independent deterministic allowances for the non-evaluating reference pass. */
public record ReferenceLimits(long maxTraversalUnits, int maxReferences, int maxDiagnostics) {
    // At most one reference per classified property head or direct operand.
    public static final ReferenceLimits DEFAULT = new ReferenceLimits(1_049_600L, 98_304, 32_768);

    public ReferenceLimits {
        if (maxTraversalUnits < 0 || maxReferences < 0 || maxDiagnostics < 0) {
            throw new IllegalArgumentException("Reference limits must be nonnegative");
        }
    }
}
