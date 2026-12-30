package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.AnalysisStage;
import com.acf.zork.parser.source.zil.completeness.CoverageObligationKind;
import java.util.Objects;

/** Named, typed predicates to be interpreted by the later evaluator. */
public sealed interface RequirementCondition permits RequirementCondition.Stage,
        RequirementCondition.Capability, RequirementCondition.Integrity, RequirementCondition.Prerequisite {

    record Stage(AnalysisStage stage) implements RequirementCondition {
        public Stage { Objects.requireNonNull(stage, "stage"); }
    }

    record Capability(CoverageObligationKind kind) implements RequirementCondition {
        public Capability { Objects.requireNonNull(kind, "kind"); }
    }

    record Integrity(IntegrityKind kind) implements RequirementCondition {
        public Integrity { Objects.requireNonNull(kind, "kind"); }
    }

    enum IntegrityKind { SOURCE, DECLARATION, REFERENCE }

    enum Prerequisite implements RequirementCondition {
        MATCHING_IDENTITIES, EXHAUSTIVE_COVERAGE
    }
}
