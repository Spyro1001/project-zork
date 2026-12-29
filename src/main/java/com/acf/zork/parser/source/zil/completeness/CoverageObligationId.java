package com.acf.zork.parser.source.zil.completeness;

import java.util.Objects;

/** Identity within the assessment's source snapshot. Role is a stable contractual
 * slot, not diagnostic prose, symbol spelling or a generated random identifier. */
public record CoverageObligationId(CoverageObligationKind kind, CoverageLocation location, String role) {
    public CoverageObligationId {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(location, "location");
        CoverageValues.identifier(role, "role");
        if (location instanceof CoverageLocation.PrerequisiteLocation
                && kind != CoverageObligationKind.PREREQUISITE_EVIDENCE
                && kind != CoverageObligationKind.SOURCE_DEPENDENCY) {
            throw new IllegalArgumentException("Only prerequisite/dependency obligations may lack a source occurrence");
        }
    }
}
