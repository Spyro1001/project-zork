package com.acf.zork.parser.source.zil.review;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Independently supplied requirement population, not reconstructed from findings.
 * This value does not register or approve a policy. */
public record ConsumerPolicy(PolicyIdentity identity, PolicyScope scope, String purpose,
                             List<EligibilityRequirement> requirements) {
    public ConsumerPolicy {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(scope, "scope");
        ReviewValues.nonblank(purpose, "purpose");
        requirements = ReviewValues.ordered(requirements, EligibilityRequirement::id,
                Comparator.comparing(EligibilityRequirement::id));
        ReviewValues.require(!requirements.isEmpty(), "Policy must declare a nonempty requirement population");
    }
}
