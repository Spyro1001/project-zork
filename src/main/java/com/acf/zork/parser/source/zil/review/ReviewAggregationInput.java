package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.CompletenessAssessment;
import com.acf.zork.parser.source.zil.completeness.RecognitionResult;
import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.semantic.SemanticAnalysisResult;
import com.acf.zork.parser.source.zil.verification.SourceVerificationResult;
import java.util.Objects;
import java.util.Optional;

/** Original producer results, including optional earlier results for interrupted
 * pipelines. The context contains identity claims, not a verified digest or
 * permission to combine incompatible evidence. No caller-supplied findings. */
public record ReviewAggregationInput(EligibilityContext context,
                                     Optional<CompletenessAssessment> assessment,
                                     Optional<RecognitionResult> recognition,
                                     Optional<SemanticAnalysisResult> semantic,
                                     Optional<IncludeResolutionResult> dependency,
                                     Optional<SourceVerificationResult.Failure> verificationFailure) {
    public ReviewAggregationInput {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(assessment, "assessment");
        Objects.requireNonNull(recognition, "recognition");
        Objects.requireNonNull(semantic, "semantic");
        Objects.requireNonNull(dependency, "dependency");
        Objects.requireNonNull(verificationFailure, "verificationFailure");
    }

    public static ReviewAggregationInput of(EligibilityContext context, CompletenessAssessment assessment) {
        return new ReviewAggregationInput(context, Optional.of(assessment), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static ReviewAggregationInput of(EligibilityContext context, CompletenessAssessment assessment,
                                            RecognitionResult recognition) {
        return new ReviewAggregationInput(context, Optional.of(assessment), Optional.of(recognition),
                Optional.empty(), Optional.empty(), Optional.empty());
    }
}
