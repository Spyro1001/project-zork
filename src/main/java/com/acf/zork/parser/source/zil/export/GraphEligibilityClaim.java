package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.review.*;
import java.util.Objects;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.require;

/** Reported strict-reference positive decision metadata. Public construction
 * and matching digest are not authority to generate a graph from source. */
public record GraphEligibilityClaim(PolicyIdentity policy, Sha256Digest evidenceSha256,
                                    UpstreamCoverage coverage, EvaluationExecutionStatus reviewExecution,
                                    boolean exhaustive, EvaluationExecutionStatus evaluationExecution,
                                    EligibilityStatus eligibility) {
    public GraphEligibilityClaim {
        Objects.requireNonNull(policy); Objects.requireNonNull(evidenceSha256); Objects.requireNonNull(coverage);
        Objects.requireNonNull(reviewExecution); Objects.requireNonNull(evaluationExecution); Objects.requireNonNull(eligibility);
        require(policy.equals(StrictStaticReferencePolicy.ID) && coverage.complete()
                && reviewExecution == EvaluationExecutionStatus.COMPLETE && exhaustive
                && evaluationExecution == EvaluationExecutionStatus.COMPLETE && eligibility == EligibilityStatus.ELIGIBLE,
                "Graph input requires coherent reported strict-reference eligibility");
    }
}
