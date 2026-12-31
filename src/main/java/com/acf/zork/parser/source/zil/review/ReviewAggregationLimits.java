package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.CompletenessLimits;
import com.acf.zork.parser.source.zil.completeness.RecognitionLimits;

/** Independent allowances. Work units measure logical operations, not elapsed
 * time. Defaults use the established recognition and assessment ceilings. */
public record ReviewAggregationLimits(long maxEvidenceVisited, int maxEvidenceAnchors,
                                      int maxFindings, long maxWorkUnits) {
    public static final ReviewAggregationLimits DEFAULT = new ReviewAggregationLimits(
            RecognitionLimits.DEFAULT.maxTraversalUnits(), CompletenessLimits.DEFAULT.maxObligations(),
            CompletenessLimits.DEFAULT.maxObligations(), CompletenessLimits.DEFAULT.maxWorkUnits());

    public ReviewAggregationLimits {
        if (maxEvidenceVisited < 0 || maxEvidenceAnchors < 0 || maxFindings < 0 || maxWorkUnits < 0) {
            throw new IllegalArgumentException("Review allowances must be nonnegative");
        }
    }
}
