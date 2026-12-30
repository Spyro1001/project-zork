package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.ExclusionRule;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Supplied disposition, not a rule evaluator. A missing decision remains either
 * undetermined with a reason or an explicitly pending requirement. */
public record RequirementOutcome(RequirementId requirement, RequirementDisposition disposition,
                                 List<EvidenceId> evidence, Optional<ExclusionRule> exclusion,
                                 Optional<BlockingReason> blockingReason, String rationale) {
    public RequirementOutcome {
        Objects.requireNonNull(requirement, "requirement");
        Objects.requireNonNull(disposition, "disposition");
        evidence = ReviewValues.ordered(evidence);
        Objects.requireNonNull(exclusion, "exclusion");
        Objects.requireNonNull(blockingReason, "blockingReason");
        ReviewValues.nonblank(rationale, "rationale");
        boolean excluded = disposition == RequirementDisposition.NOT_APPLICABLE;
        boolean blocked = disposition == RequirementDisposition.UNSATISFIED
                || disposition == RequirementDisposition.UNDETERMINED;
        ReviewValues.require(excluded == exclusion.isPresent() && blocked == blockingReason.isPresent(),
                "Disposition must match supplied exclusion and blocking reason");
        ReviewValues.require(disposition == RequirementDisposition.UNDETERMINED || !evidence.isEmpty(),
                "An established disposition requires supporting evidence");
        if (disposition == RequirementDisposition.UNSATISFIED) {
            ReviewValues.require(switch (blockingReason.orElseThrow()) {
                case COVERAGE_GAP, UNSUPPORTED_CAPABILITY, INTEGRITY_DEFECT, FAILED_STAGE, IDENTITY_MISMATCH -> true;
                default -> false;
            }, "Unsatisfied requires an established violation, not missing or contradictory evidence");
        } else if (disposition == RequirementDisposition.UNDETERMINED) {
            ReviewValues.require(switch (blockingReason.orElseThrow()) {
                case COVERAGE_GAP, UNSUPPORTED_CAPABILITY, INTEGRITY_DEFECT -> false;
                default -> true;
            }, "Undetermined cannot assert an established capability or integrity violation");
        }
    }
}
