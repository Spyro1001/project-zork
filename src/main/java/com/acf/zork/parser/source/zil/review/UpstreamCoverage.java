package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.AssessmentExecutionStatus;
import com.acf.zork.parser.source.zil.completeness.CompletenessAssessment;
import com.acf.zork.parser.source.zil.completeness.LanguageCoverageStatus;
import java.util.Objects;

/** Original Task 7 status pair. A missing assessment is Optional.empty(),
 * not a fabricated failed or incomplete assessment. */
public record UpstreamCoverage(AssessmentExecutionStatus execution, LanguageCoverageStatus coverage) {
    public UpstreamCoverage {
        Objects.requireNonNull(execution, "execution");
        Objects.requireNonNull(coverage, "coverage");
        ReviewValues.require(execution == AssessmentExecutionStatus.COMPLETE
                        || coverage == LanguageCoverageStatus.UNDETERMINED,
                "An unfinished coverage assessment cannot determine language coverage");
    }

    public static UpstreamCoverage from(CompletenessAssessment assessment) {
        return new UpstreamCoverage(assessment.executionStatus(), assessment.coverageStatus());
    }

    public boolean complete() {
        return execution == AssessmentExecutionStatus.COMPLETE && coverage == LanguageCoverageStatus.COMPLETE;
    }
}
