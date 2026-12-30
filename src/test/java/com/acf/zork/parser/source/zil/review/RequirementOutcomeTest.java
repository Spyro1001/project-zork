package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.ExclusionRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class RequirementOutcomeTest {
    @ParameterizedTest
    @EnumSource(RequirementDisposition.class)
    void fourDispositionsRemainDistinct(RequirementDisposition disposition) {
        var outcome = switch (disposition) {
            case SATISFIED -> satisfied(CAPABILITY_REQ, SUPPORTED_ID);
            case UNSATISFIED -> unsatisfied(CAPABILITY_REQ, UNSUPPORTED_ID, BlockingReason.UNSUPPORTED_CAPABILITY);
            case UNDETERMINED -> undetermined(CAPABILITY_REQ);
            case NOT_APPLICABLE -> excludedOutcome();
        };
        assertEquals(disposition, outcome.disposition());
        assertEquals(CAPABILITY_REQ, outcome.requirement());
    }

    @Test
    void positiveAndExcludedRequireEvidenceAndExplicitRules() {
        assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ,
                RequirementDisposition.SATISFIED, List.of(), Optional.empty(), Optional.empty(), "No proof"));
        assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ,
                RequirementDisposition.NOT_APPLICABLE, List.of(SUPPORTED_ID), Optional.empty(), Optional.empty(), "No rule"));
        assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ,
                RequirementDisposition.NOT_APPLICABLE, List.of(), Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION),
                Optional.empty(), "No scope proof"));
        assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ,
                RequirementDisposition.SATISFIED, List.of(SUPPORTED_ID), Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION),
                Optional.empty(), "Unexpected exclusion"));
    }

    @ParameterizedTest
    @EnumSource(value = BlockingReason.class, names = {"MISSING_EVIDENCE", "CONTRADICTORY_EVIDENCE", "UNKNOWN_APPLICABILITY", "RESOURCE_EXHAUSTION"})
    void uncertaintyIsNotAnEstablishedViolation(BlockingReason reason) {
        var outcome = new RequirementOutcome(CAPABILITY_REQ, RequirementDisposition.UNDETERMINED, List.of(),
                Optional.empty(), Optional.of(reason), "Uncertain");
        assertEquals(reason, outcome.blockingReason().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> unsatisfied(CAPABILITY_REQ, UNSUPPORTED_ID, reason));
    }

    @ParameterizedTest
    @EnumSource(value = BlockingReason.class, names = {"COVERAGE_GAP", "UNSUPPORTED_CAPABILITY", "INTEGRITY_DEFECT"})
    void knownViolationsAreNotUndetermined(BlockingReason reason) {
        assertEquals(reason, unsatisfied(CAPABILITY_REQ, UNSUPPORTED_ID, reason).blockingReason().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ,
                RequirementDisposition.UNDETERMINED, List.of(), Optional.empty(), Optional.of(reason), "Wrong reason"));
    }

    @Test
    void blockedDispositionRequiresReason() {
        for (var disposition : List.of(RequirementDisposition.UNSATISFIED, RequirementDisposition.UNDETERMINED)) {
            assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ,
                    disposition, List.of(UNSUPPORTED_ID), Optional.empty(), Optional.empty(), "No reason"));
        }
    }

    @Test
    void outcomeAndEffectCopyAndCanonicalizeReferenceLists() {
        var ids = new ArrayList<>(List.of(SUPPORTED_ID, PROOF_ID));
        var outcome = new RequirementOutcome(CAPABILITY_REQ, RequirementDisposition.SATISFIED, ids, Optional.empty(),
                Optional.empty(), "Positive supplied evidence");
        var effect = new RequirementEffect(CAPABILITY_REQ, GAP_ID, ids, "Consequence");
        ids.clear();
        assertEquals(List.of(PROOF_ID, SUPPORTED_ID), outcome.evidence());
        assertEquals(outcome.evidence(), effect.evidence());
        assertThrows(UnsupportedOperationException.class, () -> outcome.evidence().clear());
        assertThrows(UnsupportedOperationException.class, () -> effect.evidence().clear());
        assertThrows(IllegalArgumentException.class, () -> new RequirementEffect(CAPABILITY_REQ, GAP_ID, List.of(), "No link"));
        assertThrows(IllegalArgumentException.class, () -> new RequirementEffect(CAPABILITY_REQ, GAP_ID,
                List.of(PROOF_ID, PROOF_ID), "Duplicate link"));
        assertThrows(IllegalArgumentException.class, () -> new RequirementOutcome(CAPABILITY_REQ, RequirementDisposition.SATISFIED,
                List.of(PROOF_ID, PROOF_ID), Optional.empty(), Optional.empty(), "Duplicate link"));
    }
}
