package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityResultTest {
    static Stream<Arguments> combinations() {
        var cases = new ArrayList<Arguments>();
        for (var execution : EvaluationExecutionStatus.values())
            for (var decision : EligibilityStatus.values())
                for (var disposition : RequirementDisposition.values())
                    for (var identityMatched : List.of(false, true))
                        for (var reconciled : List.of(false, true))
                            cases.add(Arguments.of(execution, decision, disposition, identityMatched, reconciled));
        return cases.stream();
    }

    /** Independently derived truth table for all 96 status combinations.
     * Blocked results may carry valid partial outcomes and an independent
     * reason; only positive results require all five predicates. */
    @ParameterizedTest
    @MethodSource("combinations")
    void exhaustiveStatusMatrix(EvaluationExecutionStatus execution, EligibilityStatus decision,
                                RequirementDisposition disposition, boolean identityMatched, boolean reconciled) {
        var observed = identityMatched ? SNAPSHOT : MISSING;
        var context = new EligibilityContext(SNAPSHOT, observed);
        var outcome = switch (disposition) {
            case SATISFIED -> satisfied(CAPABILITY_REQ, SUPPORTED_ID);
            case NOT_APPLICABLE -> excludedOutcome();
            case UNSATISFIED -> unsatisfied(CAPABILITY_REQ, UNSUPPORTED_ID, BlockingReason.UNSUPPORTED_CAPABILITY);
            case UNDETERMINED -> undetermined(CAPABILITY_REQ);
        };
        var anchor = switch (disposition) {
            case SATISFIED, UNDETERMINED -> supported(observed);
            case NOT_APPLICABLE -> excluded(observed);
            case UNSATISFIED -> unsupported(observed);
        };
        var review = report(observed, List.of(proof(observed), anchor), List.of());
        var reasons = new ArrayList<BlockingReason>();
        outcome.blockingReason().ifPresent(reasons::add);
        if (decision == EligibilityStatus.BLOCKED && reasons.isEmpty()) reasons.add(BlockingReason.CONTRADICTORY_EVIDENCE);
        var identityOutcome = satisfied(IDENTITY_REQ, PROOF_ID);
        boolean accepted = decision == EligibilityStatus.BLOCKED
                || (execution == EvaluationExecutionStatus.COMPLETE && identityMatched && reconciled
                && (disposition == RequirementDisposition.SATISFIED || disposition == RequirementDisposition.NOT_APPLICABLE));
        if (accepted) {
            var result = result(context, review, execution, decision, List.of(identityOutcome, outcome), List.of(),
                    reconciled, List.of(), reasons);
            assertEquals(decision, result.eligibility());
            assertEquals(execution, result.execution());
            assertEquals(Optional.of(COMPLETE), result.review().upstreamCoverage());
        } else {
            assertThrows(IllegalArgumentException.class, () -> result(context, review, execution, decision,
                    List.of(identityOutcome, outcome), List.of(), reconciled, List.of(), reasons));
        }
    }

    static Stream<Arguments> upstreamStatuses() {
        return Stream.of(Arguments.of(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE, true),
                Arguments.of(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL, false),
                Arguments.of(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.UNDETERMINED, false),
                Arguments.of(AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED, false),
                Arguments.of(AssessmentExecutionStatus.FAILED, LanguageCoverageStatus.UNDETERMINED, false));
    }

    @ParameterizedTest
    @MethodSource("upstreamStatuses")
    void strictResultPreservesIndependentCoverageAxes(AssessmentExecutionStatus execution,
                                                    LanguageCoverageStatus coverage, boolean possible) {
        var base = eligible();
        var statuses = new UpstreamCoverage(execution, coverage);
        var review = new ReviewReport(SNAPSHOT, Optional.of(statuses), EvaluationExecutionStatus.COMPLETE, true,
                base.review().evidence(), List.of(), COUNTS, "Original coverage pair");
        if (possible) {
            assertEquals(EligibilityStatus.ELIGIBLE, result(MATCHING, review, EvaluationExecutionStatus.COMPLETE,
                    EligibilityStatus.ELIGIBLE, base.outcomes(), List.of(), true, List.of(), List.of()).eligibility());
        } else {
            assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, EvaluationExecutionStatus.COMPLETE,
                    EligibilityStatus.ELIGIBLE, base.outcomes(), List.of(), true, List.of(), List.of()));
        }
        var blocked = result(MATCHING, review, EvaluationExecutionStatus.COMPLETE, EligibilityStatus.BLOCKED,
                base.outcomes(), List.of(), true, List.of(), List.of(BlockingReason.CONTRADICTORY_EVIDENCE));
        assertEquals(statuses, blocked.review().upstreamCoverage().orElseThrow());
    }

    @Test
    void incompleteUpstreamCannotClaimDeterminedCoverage() {
        for (var execution : List.of(AssessmentExecutionStatus.INCOMPLETE, AssessmentExecutionStatus.FAILED)) {
            for (var coverage : List.of(LanguageCoverageStatus.COMPLETE, LanguageCoverageStatus.PARTIAL)) {
                assertThrows(IllegalArgumentException.class, () -> new UpstreamCoverage(execution, coverage));
            }
        }
    }

    @Test
    void oneIndependentIntegrityFindingAffectsTwoRequirementsWithoutDuplication() {
        var code = SemanticDiagnosticCode.DUPLICATE_DECLARATION;
        var anchor = new EvidenceAnchor.Integrity(new EvidenceId("duplicate"), SNAPSHOT,
                new SemanticDiagnostic(code, "Duplicate declaration", span(ENTRY, 0)), Optional.empty());
        var finding = finding(GAP_ID, ReviewFindingKind.DUPLICATE_DECLARATION, anchor.id());
        var report = report(SNAPSHOT, List.of(anchor), List.of(finding));
        var declaration = new RequirementId("unique-declaration");
        var ownership = new RequirementId("unique-ownership");
        var condition = new RequirementCondition.Integrity(RequirementCondition.IntegrityKind.DECLARATION);
        var policy = new ConsumerPolicy(POLICY_ID, PolicyScope.STRICT_STATIC_REFERENCE, "Synthetic integrity contract",
                List.of(new EligibilityRequirement(declaration, condition, "Unique declarations", List.of()),
                        new EligibilityRequirement(ownership, condition, "Unique symbol ownership", List.of())));
        var a = unsatisfied(declaration, anchor.id(), BlockingReason.INTEGRITY_DEFECT);
        var b = unsatisfied(ownership, anchor.id(), BlockingReason.INTEGRITY_DEFECT);
        var e1 = new RequirementEffect(declaration, GAP_ID, List.of(anchor.id()), "First consequence");
        var e2 = new RequirementEffect(ownership, GAP_ID, List.of(anchor.id()), "Second consequence");
        var decision = new EligibilityResult(Optional.of(POLICY_ID), Optional.of(policy), MATCHING, report,
                EvaluationExecutionStatus.COMPLETE, EligibilityStatus.BLOCKED, List.of(a, b), List.of(e2, e1),
                new RequirementAccounting(true, List.of(), COUNTS), List.of(BlockingReason.INTEGRITY_DEFECT),
                "Independent integrity defect");
        assertEquals(List.of(finding), decision.review().findings());
        assertEquals(List.of(e1, e2), decision.effects());
        assertEquals(EligibilityStatus.BLOCKED, decision.eligibility());
        assertEquals(COMPLETE, decision.review().upstreamCoverage().orElseThrow());
        assertEquals(EvaluationExecutionStatus.COMPLETE, decision.execution());
    }

    @Test
    void rejectsDanglingEffectsAndUnknownOutcomeEvidence() {
        var base = eligible();
        var outcome = satisfied(CAPABILITY_REQ, new EvidenceId("absent"));
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, base.review(), base.execution(),
                base.eligibility(), List.of(satisfied(IDENTITY_REQ, PROOF_ID), outcome), List.of(), true, List.of(), List.of()));
        var effect = new RequirementEffect(CAPABILITY_REQ, GAP_ID, List.of(SUPPORTED_ID), "Missing finding");
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, base.review(), base.execution(),
                base.eligibility(), base.outcomes(), List.of(effect), true, List.of(), List.of()));
        var finding = finding(GAP_ID, ReviewFindingKind.READER_EVALUATION, PROOF_ID);
        var review = report(SNAPSHOT, base.review().evidence(), List.of(finding));
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, base.execution(),
                base.eligibility(), base.outcomes(), List.of(effect), true, List.of(), List.of()));
        var linked = new RequirementEffect(IDENTITY_REQ, GAP_ID, List.of(PROOF_ID), "Linked finding");
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, base.execution(),
                base.eligibility(), base.outcomes(), List.of(linked, linked), true, List.of(), List.of()));
    }

    @Test
    void pendingAndEvaluatedMustExactlyPartitionThePolicy() {
        var base = eligible();
        var one = List.of(satisfied(IDENTITY_REQ, PROOF_ID));
        var reasons = List.of(BlockingReason.INCOMPLETE_EVALUATION);
        var good = result(MATCHING, base.review(), EvaluationExecutionStatus.INCOMPLETE, EligibilityStatus.BLOCKED,
                one, List.of(), true, List.of(CAPABILITY_REQ), reasons);
        assertEquals(List.of(CAPABILITY_REQ), good.accounting().pending());
        for (var wrong : List.of(List.<RequirementId>of(), List.of(IDENTITY_REQ), List.of(new RequirementId("unknown")),
                List.of(CAPABILITY_REQ, CAPABILITY_REQ))) {
            assertThrows(IllegalArgumentException.class, () -> result(MATCHING, base.review(), EvaluationExecutionStatus.INCOMPLETE,
                    EligibilityStatus.BLOCKED, one, List.of(), true, wrong, reasons));
        }
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, base.review(), EvaluationExecutionStatus.COMPLETE,
                EligibilityStatus.BLOCKED, one, List.of(), true, List.of(CAPABILITY_REQ), reasons));
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, base.review(), EvaluationExecutionStatus.INCOMPLETE,
                EligibilityStatus.BLOCKED, List.of(one.getFirst(), one.getFirst()), List.of(), true, List.of(CAPABILITY_REQ), reasons));
    }

    @Test
    void missingPolicyRemainsBlockedAndDoesNotInventRequirements() {
        var review = report(MISSING, List.of(), List.of());
        var accounting = new RequirementAccounting(false, List.of(), COUNTS);
        var unknown = new EligibilityResult(Optional.of(POLICY_ID), Optional.empty(), new EligibilityContext(SNAPSHOT, MISSING),
                review, EvaluationExecutionStatus.COMPLETE, EligibilityStatus.BLOCKED, List.of(), List.of(), accounting,
                List.of(BlockingReason.UNKNOWN_POLICY), "Unknown policy");
        assertTrue(unknown.policy().isEmpty());
        assertTrue(unknown.outcomes().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new EligibilityResult(Optional.of(POLICY_ID), Optional.empty(),
                MATCHING, report(SNAPSHOT, List.of(), List.of()), EvaluationExecutionStatus.COMPLETE, EligibilityStatus.ELIGIBLE,
                List.of(), List.of(), accounting, List.of(), "No vacuous success"));
        assertThrows(IllegalArgumentException.class, () -> new EligibilityResult(Optional.empty(), Optional.empty(),
                MATCHING, report(SNAPSHOT, List.of(), List.of()), EvaluationExecutionStatus.COMPLETE, EligibilityStatus.BLOCKED,
                List.of(), List.of(), new RequirementAccounting(true, List.of(), COUNTS),
                List.of(BlockingReason.UNKNOWN_POLICY), "Unknown population cannot be established"));
    }

    @Test
    void mismatchedPolicyIdentityCannotAuthorizePositiveResult() {
        var base = eligible();
        var different = new PolicyIdentity(POLICY_ID.consumer(), POLICY_ID.name(), "2.0.0");
        assertThrows(IllegalArgumentException.class, () -> new EligibilityResult(Optional.of(different), base.policy(), MATCHING,
                base.review(), base.execution(), base.eligibility(), base.outcomes(), base.effects(), base.accounting(),
                base.blockingReasons(), "Wrong policy version"));
        var blocked = new EligibilityResult(Optional.of(different), base.policy(), MATCHING, base.review(),
                base.execution(), EligibilityStatus.BLOCKED, base.outcomes(), base.effects(), base.accounting(),
                List.of(BlockingReason.IDENTITY_MISMATCH), "Wrong policy version");
        assertEquals(different, blocked.requestedPolicy().orElseThrow());
        assertEquals(POLICY_ID, blocked.policy().orElseThrow().identity());
    }

    @Test
    void policyTextAloneCannotEstablishSatisfactionOrExclusion() {
        var anchor = new EvidenceAnchor.Policy(new EvidenceId("rule"), SNAPSHOT, POLICY_ID, CAPABILITY_REQ,
                Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION));
        var review = report(SNAPSHOT, List.of(proof(SNAPSHOT), anchor), List.of());
        var first = satisfied(IDENTITY_REQ, PROOF_ID);
        for (var outcome : List.of(satisfied(CAPABILITY_REQ, anchor.id()), new RequirementOutcome(CAPABILITY_REQ,
                RequirementDisposition.NOT_APPLICABLE, List.of(anchor.id()),
                Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION), Optional.empty(), "Only rule text"))) {
            assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, EvaluationExecutionStatus.COMPLETE,
                    EligibilityStatus.ELIGIBLE, List.of(first, outcome), List.of(), true, List.of(), List.of()));
        }
    }

    @Test
    void undeclaredExclusionRejectedEvenWithPositiveEvidence() {
        var review = report(SNAPSHOT, List.of(proof(SNAPSHOT), excluded(SNAPSHOT)), List.of());
        var invalid = new RequirementOutcome(CAPABILITY_REQ, RequirementDisposition.NOT_APPLICABLE, List.of(EXCLUDED_ID),
                Optional.of(ExclusionRule.BEHAVIORAL_EVALUATION), Optional.empty(), "Not declared");
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, EvaluationExecutionStatus.COMPLETE,
                EligibilityStatus.ELIGIBLE, List.of(satisfied(IDENTITY_REQ, PROOF_ID), invalid), List.of(), true, List.of(), List.of()));
    }

    @Test
    void unrelatedPositiveStageProofCannotJustifyExclusion() {
        var report = report(SNAPSHOT, List.of(proof(SNAPSHOT)), List.of());
        var outcome = new RequirementOutcome(CAPABILITY_REQ, RequirementDisposition.NOT_APPLICABLE, List.of(PROOF_ID),
                Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION), Optional.empty(), "Unrelated prerequisite proof");
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, report, EvaluationExecutionStatus.COMPLETE,
                EligibilityStatus.ELIGIBLE, List.of(satisfied(IDENTITY_REQ, PROOF_ID), outcome), List.of(),
                true, List.of(), List.of()));
    }

    @Test
    void matchingContextDoesNotPermitForeignEvidence() {
        var base = eligible();
        var foreign = new EvidenceSnapshot(SNAPSHOT.source(), SNAPSHOT.importer(), SNAPSHOT.profile(),
                SNAPSHOT.scope(), Optional.of(new com.acf.zork.parser.source.zil.manifest.Sha256Digest("9".repeat(64))));
        var review = report(SNAPSHOT, List.of(proof(SNAPSHOT), supported(foreign)), List.of());
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, base.execution(),
                base.eligibility(), base.outcomes(), List.of(), true, List.of(), List.of()));
        var blocked = result(MATCHING, review, base.execution(), EligibilityStatus.BLOCKED, base.outcomes(),
                List.of(), true, List.of(), List.of(BlockingReason.IDENTITY_MISMATCH));
        assertEquals(foreign, blocked.review().evidence().stream().filter(e -> e.id().equals(SUPPORTED_ID)).findFirst().orElseThrow().snapshot());
    }

    @Test
    void retainedUnsupportedObligationContradictsPositiveStrictResult() {
        var base = eligible();
        var review = report(SNAPSHOT, List.of(proof(SNAPSHOT), supported(SNAPSHOT), unsupported(SNAPSHOT)), List.of());
        assertThrows(IllegalArgumentException.class, () -> result(MATCHING, review, base.execution(),
                base.eligibility(), base.outcomes(), List.of(), true, List.of(), List.of()));
        assertEquals(EligibilityStatus.BLOCKED, result(MATCHING, review, base.execution(), EligibilityStatus.BLOCKED,
                base.outcomes(), List.of(), true, List.of(), List.of(BlockingReason.CONTRADICTORY_EVIDENCE)).eligibility());
    }

    @Test
    void exhaustionRetainsObservedGapAndExplicitPendingRequirements() {
        var limit = new ProcessingAccounting(1, 1, 2, Optional.of(ProcessingAccounting.Limit.EVALUATION_WORK));
        var gap = finding(GAP_ID, ReviewFindingKind.UNSUPPORTED_CAPABILITY, UNSUPPORTED_ID);
        var review = report(MISSING, List.of(unsupported(MISSING)), List.of(gap));
        var outcomes = List.of(unsatisfied(CAPABILITY_REQ, UNSUPPORTED_ID, BlockingReason.UNSUPPORTED_CAPABILITY));
        var accounting = new RequirementAccounting(true, List.of(IDENTITY_REQ), limit);
        var reasons = List.of(BlockingReason.RESOURCE_EXHAUSTION, BlockingReason.UNSUPPORTED_CAPABILITY);
        var decision = new EligibilityResult(Optional.of(POLICY_ID), Optional.of(POLICY), new EligibilityContext(SNAPSHOT, MISSING),
                review, EvaluationExecutionStatus.INCOMPLETE, EligibilityStatus.BLOCKED, outcomes, List.of(), accounting, reasons,
                "Work exhausted with retained evidence");
        assertEquals(List.of(gap), decision.review().findings());
        assertEquals(List.of(IDENTITY_REQ), decision.accounting().pending());
        assertThrows(IllegalArgumentException.class, () -> new EligibilityResult(decision.requestedPolicy(), decision.policy(),
                decision.context(), review, decision.execution(), decision.eligibility(), outcomes, List.of(), accounting,
                List.of(BlockingReason.UNSUPPORTED_CAPABILITY), "Missing resource reason"));
    }

    @Test
    void resultListsAreImmutableAndConcurrentConstructionIsEquivalent() throws Exception {
        var base = eligible();
        var mutable = new ArrayList<>(base.outcomes());
        Collections.reverse(mutable);
        var reconstructed = result(MATCHING, base.review(), base.execution(), base.eligibility(), mutable,
                new ArrayList<>(), true, new ArrayList<>(), new ArrayList<>());
        mutable.clear();
        assertEquals(base, reconstructed);
        assertEquals(base.hashCode(), reconstructed.hashCode());
        assertThrows(UnsupportedOperationException.class, () -> reconstructed.outcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> reconstructed.effects().clear());
        assertThrows(UnsupportedOperationException.class, () -> reconstructed.blockingReasons().clear());
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Callable<EligibilityResult>>();
            for (int i = 0; i < 32; i++) tasks.add(() -> {
                assertEquals(base.hashCode(), reconstructed.hashCode());
                return eligible();
            });
            for (var future : executor.invokeAll(tasks)) assertEquals(base, future.get());
        }
    }
}
