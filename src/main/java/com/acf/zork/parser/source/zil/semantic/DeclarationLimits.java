package com.acf.zork.parser.source.zil.semantic;

/** First-pass deterministic operation allowances; not compiler or heap limits. */
public record DeclarationLimits(long maxTraversalUnits, int maxCandidates,
                         int maxSymbols, int maxDiagnostics) {
    public static final DeclarationLimits DEFAULT = new DeclarationLimits(1_049_600L, 32_768, 65_536, 32_768);

    public DeclarationLimits {
        if (maxTraversalUnits < 0 || maxCandidates < 0 || maxSymbols < 0 || maxDiagnostics < 0) {
            throw new IllegalArgumentException("Declaration limits must be nonnegative");
        }
    }
}
