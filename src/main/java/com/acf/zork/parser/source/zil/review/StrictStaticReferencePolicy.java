package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.*;
import java.util.*;

/** Fixed reference contract. Not a registry or authorization for other consumers. */
public final class StrictStaticReferencePolicy {
    private StrictStaticReferencePolicy() {}
    public static final PolicyIdentity ID = new PolicyIdentity(new ConsumerIdentity("static-reference"),
            "strict-static-eligibility", "1.0.0");
    public static final ConsumerPolicy POLICY = create();

    private static ConsumerPolicy create() {
        var requirements = new ArrayList<EligibilityRequirement>();
        int i = 0;
        for (var stage : List.of(AnalysisStage.SOURCE_IDENTITY, AnalysisStage.LEXICAL,
                AnalysisStage.STRUCTURAL, AnalysisStage.DEPENDENCY, AnalysisStage.STATIC_SEMANTIC,
                AnalysisStage.COMPLETENESS)) {
            requirements.add(requirement("REQ-STG-0" + ++i, new RequirementCondition.Stage(stage), stage.name(), List.of()));
        }
        for (var kind : List.of(CoverageObligationKind.ACTIVE_TOP_LEVEL_FORM,
                CoverageObligationKind.DECLARATION_KIND_AND_CONTEXT, CoverageObligationKind.DECLARATION_PROPERTY,
                CoverageObligationKind.PROPERTY_VALUE_EXPRESSION, CoverageObligationKind.SYMBOLIC_REFERENCE,
                CoverageObligationKind.READER_CONSTRUCT, CoverageObligationKind.SOURCE_DEPENDENCY,
                CoverageObligationKind.UNCLASSIFIED_ACTIVE_CONSTRUCT, CoverageObligationKind.PREREQUISITE_EVIDENCE)) {
            requirements.add(requirement("REQ-CAP-" + kind.contractId().substring(3), new RequirementCondition.Capability(kind),
                    kind.name(), exclusions(kind)));
        }
        i = 0;
        for (var kind : List.of(RequirementCondition.IntegrityKind.SOURCE, RequirementCondition.IntegrityKind.DECLARATION,
                RequirementCondition.IntegrityKind.REFERENCE)) {
            requirements.add(requirement("REQ-INT-0" + ++i, new RequirementCondition.Integrity(kind), kind.name(), List.of()));
        }
        requirements.add(requirement("REQ-PRE-01", RequirementCondition.Prerequisite.MATCHING_IDENTITIES, "Matching identities", List.of()));
        requirements.add(requirement("REQ-PRE-02", RequirementCondition.Prerequisite.EXHAUSTIVE_COVERAGE, "Exhaustive coverage", List.of()));
        return new ConsumerPolicy(ID, PolicyScope.STRICT_STATIC_REFERENCE,
                "Strict static analysis reference for independently authored synthetic material", requirements);
    }

    static List<ExclusionRule> exclusions(CoverageObligationKind kind) {
        return switch (kind) {
            case ACTIVE_TOP_LEVEL_FORM -> List.of(ExclusionRule.ESTABLISHED_INERT_CONTEXT);
            case DECLARATION_KIND_AND_CONTEXT, READER_CONSTRUCT -> List.of(ExclusionRule.values());
            case PROPERTY_VALUE_EXPRESSION -> List.of(ExclusionRule.BEHAVIORAL_EVALUATION);
            case UNCLASSIFIED_ACTIVE_CONSTRUCT -> List.of(ExclusionRule.ESTABLISHED_INERT_CONTEXT,
                    ExclusionRule.ESTABLISHED_READER_SUPPRESSION);
            default -> List.of();
        };
    }

    private static EligibilityRequirement requirement(String id, RequirementCondition condition, String description,
                                                      List<ExclusionRule> exclusions) {
        return new EligibilityRequirement(new RequirementId(id), condition, description, exclusions);
    }
}
