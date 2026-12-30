package com.acf.zork.parser.source.zil.review;

import java.util.List;
import java.util.Objects;

/** Policy-relative consequence of an observation for one named requirement.
 * Findings themselves have no global blocking switch. */
public record RequirementEffect(RequirementId requirement, FindingId finding,
                                List<EvidenceId> evidence, String rationale) {
    public RequirementEffect {
        Objects.requireNonNull(requirement, "requirement");
        Objects.requireNonNull(finding, "finding");
        evidence = ReviewValues.ordered(evidence);
        ReviewValues.require(!evidence.isEmpty(), "Effect requires evidence supporting the relationship");
        ReviewValues.nonblank(rationale, "rationale");
    }
}
