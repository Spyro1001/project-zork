package com.acf.zork.parser.source.zil.review;

/** Logical independent allowances for evaluation, including binding and effects. */
public record EligibilityEvaluationLimits(long maxRequirements, long maxEvidenceVisited,
                                          long maxEffects, long maxWorkUnits) {
    public static final EligibilityEvaluationLimits DEFAULT =
            new EligibilityEvaluationLimits(1024, 4194304, 4194304, 4194304);
    public EligibilityEvaluationLimits {
        if (maxRequirements < 0 || maxEvidenceVisited < 0 || maxEffects < 0 || maxWorkUnits < 0)
            throw new IllegalArgumentException("Evaluation allowances must be nonnegative");
    }
}
