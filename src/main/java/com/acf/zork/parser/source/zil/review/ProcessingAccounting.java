package com.acf.zork.parser.source.zil.review;

import java.util.Objects;
import java.util.Optional;

/** Independent observed counters; no claim of undiscovered population size.
 * Resource ceilings and counter placement are owned by the executing passes. */
public record ProcessingAccounting(long evidenceVisited, long requirementsVisited,
                                   long workUnits, Optional<Limit> exhaustedLimit) {
    public ProcessingAccounting {
        ReviewValues.require(evidenceVisited >= 0 && requirementsVisited >= 0 && workUnits >= 0,
                "Processing counts cannot be negative");
        Objects.requireNonNull(exhaustedLimit, "exhaustedLimit");
    }
    public enum Limit { EVIDENCE_TRAVERSAL, REQUIREMENT_COUNT, FINDING_COUNT, EVALUATION_WORK, EVIDENCE_COUNT, EFFECT_COUNT }
}

