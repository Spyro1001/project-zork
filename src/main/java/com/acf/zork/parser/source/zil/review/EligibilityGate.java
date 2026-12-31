package com.acf.zork.parser.source.zil.review;

import java.util.Objects;
import java.util.function.Supplier;

/** Re-evaluate trusted current in-process producer inputs. A public result
 * record or a digest alone is not authority to invoke the protected operation.
 * The supplied operation must use the same immutable input checked here. */
public final class EligibilityGate {
    public void requireEligible(PolicyIdentity requested, ReviewAggregationInput current, EligibilityResult decision) {
        if (decision == null || decision.eligibility() != EligibilityStatus.ELIGIBLE
                || requested == null || current == null)
            throw new EligibilityRejectionException("Positive current reference decision required");
        var actual = new EligibilityEvaluator().evaluate(requested, current);
        if (actual.eligibility() != EligibilityStatus.ELIGIBLE || !actual.equals(decision))
            throw new EligibilityRejectionException("Decision does not match current evaluated policy and evidence");
    }

    public <T> T execute(PolicyIdentity requested, ReviewAggregationInput current,
                         EligibilityResult decision, Supplier<T> protectedOperation) {
        Objects.requireNonNull(protectedOperation);
        requireEligible(requested, current, decision);
        return protectedOperation.get();
    }
}
