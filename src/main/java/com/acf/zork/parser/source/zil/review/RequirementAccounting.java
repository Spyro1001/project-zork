package com.acf.zork.parser.source.zil.review;

import java.util.List;
import java.util.Objects;

/** Expected requirements are declared independently in ConsumerPolicy.
 * Pending and evaluated requirements partition that population in a result.
 * A producer must separately establish that the policy population is recognized
 * and exhaustive; the value alone is not evidence of that verification. */
public record RequirementAccounting(boolean populationEstablished, List<RequirementId> pending,
                                    ProcessingAccounting processing) {
    public RequirementAccounting {
        pending = ReviewValues.ordered(pending);
        Objects.requireNonNull(processing, "processing");
    }
}
