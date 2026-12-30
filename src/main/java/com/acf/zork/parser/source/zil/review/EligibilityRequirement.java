package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.ExclusionRule;
import java.util.List;
import java.util.Objects;

/** Exclusions must be explicitly declared for this requirement; they do not
 * establish their own applicability. Mandatory prerequisites cannot be excluded. */
public record EligibilityRequirement(RequirementId id, RequirementCondition condition,
                                     String description, List<ExclusionRule> allowedExclusions) {
    public EligibilityRequirement {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(condition, "condition");
        ReviewValues.nonblank(description, "description");
        allowedExclusions = ReviewValues.ordered(allowedExclusions, e -> e,
                java.util.Comparator.comparing(Enum::name));
        ReviewValues.require(allowedExclusions.isEmpty() || condition instanceof RequirementCondition.Capability,
                "Only a capability requirement may declare an exclusion");
    }
}
