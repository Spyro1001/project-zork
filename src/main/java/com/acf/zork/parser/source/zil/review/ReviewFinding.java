package com.acf.zork.parser.source.zil.review;

import java.util.List;
import java.util.Objects;

/** One policy-neutral observation. Independent findings retain their identities
 * even if their provenance is the same. */
public record ReviewFinding(FindingId id, ReviewFindingKind kind, EvidenceId primaryEvidence,
                            List<EvidenceId> evidence, String rationale) {
    public ReviewFinding {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(primaryEvidence, "primaryEvidence");
        evidence = ReviewValues.ordered(evidence);
        ReviewValues.require(evidence.contains(primaryEvidence), "Finding must retain its primary evidence");
        ReviewValues.nonblank(rationale, "rationale");
    }
}
