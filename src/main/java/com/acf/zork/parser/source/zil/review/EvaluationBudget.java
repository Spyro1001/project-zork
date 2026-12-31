package com.acf.zork.parser.source.zil.review;

import java.util.Optional;
import static com.acf.zork.parser.source.zil.review.ProcessingAccounting.Limit.*;

/** Invocation-local, overflow-safe logical accounting. */
final class EvaluationBudget {
    private final EligibilityEvaluationLimits limits;
    private long visits, requirements, effects, work;
    EvaluationBudget(EligibilityEvaluationLimits limits) { this.limits = limits; }
    void work(long amount) {
        if (amount > limits.maxWorkUnits() - work) throw new Exhausted(EVALUATION_WORK);
        work += amount;
    }
    void visit() {
        if (visits == limits.maxEvidenceVisited()) throw new Exhausted(EVIDENCE_TRAVERSAL);
        work(1); visits++;
    }
    void requirement() {
        if (requirements == limits.maxRequirements()) throw new Exhausted(REQUIREMENT_COUNT);
        work(1); requirements++;
    }
    void effect() {
        if (effects == limits.maxEffects()) throw new Exhausted(EFFECT_COUNT);
        work(1); effects++;
    }
    ProcessingAccounting accounting(ProcessingAccounting.Limit limit) {
        return new ProcessingAccounting(visits, requirements, work, Optional.ofNullable(limit));
    }
    static final class Exhausted extends RuntimeException {
        final ProcessingAccounting.Limit limit;
        Exhausted(ProcessingAccounting.Limit limit) { this.limit = limit; }
    }
}
