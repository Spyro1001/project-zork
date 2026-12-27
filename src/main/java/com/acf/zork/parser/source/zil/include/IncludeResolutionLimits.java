package com.acf.zork.parser.source.zil.include;

/** Deterministic operation budgets, not historical compiler or JVM heap limits.
 * Zero allowances are valid, permitting exact boundary testing. */
public record IncludeResolutionLimits(int maxDocuments, long maxDecodedSourceUnits,
                                      int maxDirectiveCandidates, long maxCycleWitnessOccurrences) {
    public static final IncludeResolutionLimits DEFAULT = new IncludeResolutionLimits(
            1_024, 1_048_576L, 32_768, 32_768L);

    public IncludeResolutionLimits {
        if (maxDocuments < 0 || maxDecodedSourceUnits < 0 || maxDirectiveCandidates < 0
                || maxCycleWitnessOccurrences < 0) {
            throw new IllegalArgumentException("Include resolution limits must be nonnegative");
        }
    }
}
