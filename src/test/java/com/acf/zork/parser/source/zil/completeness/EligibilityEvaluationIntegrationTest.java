package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityEvaluationIntegrationTest {
    @TempDir Path root;
    private final EligibilityEvaluator evaluator = new EligibilityEvaluator();
    private final PolicyIdentity policy = StrictStaticReferencePolicy.ID;

    private ReviewAggregationInput input(String text) throws Exception {
        var semantic = RecognitionFixtures.success(root, text);
        var recognition = new UnsupportedConstructRecognizer().recognize(semantic);
        var assessment = new CompletenessAssessor().assess(semantic, recognition);
        var claim = EvidenceSnapshot.of(assessment.identity(), assessment.profile(), assessment.scope(),
                new Sha256Digest("0".repeat(64)));
        var draft = new ReviewAggregationInput(new EligibilityContext(claim, claim), Optional.of(assessment),
                Optional.of(recognition), Optional.of(semantic), Optional.empty(), Optional.empty());
        var digest = EvidenceSnapshotBinder.fingerprint(draft);
        var bound = EvidenceSnapshot.of(assessment.identity(), assessment.profile(), assessment.scope(), digest);
        return withContext(draft, new EligibilityContext(bound, bound));
    }

    private static ReviewAggregationInput withContext(ReviewAggregationInput input, EligibilityContext context) {
        return new ReviewAggregationInput(context, input.assessment(), input.recognition(), input.semantic(),
                input.dependency(), input.verificationFailure());
    }

    @Test void emptyAcceptedSourceIsEligibleNotVacuously() throws Exception {
        var current = input("");
        var actual = evaluator.evaluate(policy, current);
        assertEquals(EligibilityStatus.ELIGIBLE, actual.eligibility(), actual.toString());
        assertEquals(20, actual.outcomes().size());
        assertTrue(actual.outcomes().stream().allMatch(o -> o.disposition() == RequirementDisposition.SATISFIED));
        assertTrue(actual.accounting().populationEstablished());
        assertTrue(actual.blockingReasons().isEmpty());
        assertEquals("entered", new EligibilityGate().execute(policy, current, actual, () -> "entered"));
    }

    @Test void supportedSyntheticDeclarationAndExclusionAreEligible() throws Exception {
        var actual = evaluator.evaluate(policy, input("<ROUTINE MEASURE ()> <OBJECT SENSOR (ACTION MEASURE)>"));
        assertEquals(EligibilityStatus.ELIGIBLE, actual.eligibility(), actual.toString());
        assertTrue(actual.review().findings().stream().anyMatch(f -> f.kind() == ReviewFindingKind.JUSTIFIED_EXCLUSION));
    }

    @Test void uniformlyExcludedCategoryRetainsExplicitRule() throws Exception {
        var actual = evaluator.evaluate(policy, input("'<OBJECT SENSOR>"));
        assertEquals(EligibilityStatus.ELIGIBLE, actual.eligibility(), actual.toString());
        assertTrue(actual.outcomes().stream().anyMatch(o -> o.disposition() == RequirementDisposition.NOT_APPLICABLE
                && o.exclusion().isPresent()));
    }

    @Test void completeCoverageDoesNotAuthorizeIntegrityDefects() throws Exception {
        var actual = evaluator.evaluate(policy, input("<ROUTINE MEASURE ()> <ROUTINE MEASURE ()> <OBJECT SENSOR (ACTION MEASURE)> <OBJECT TOOL (ACTION ABSENT)>"));
        assertEquals(LanguageCoverageStatus.COMPLETE, actual.review().upstreamCoverage().orElseThrow().coverage());
        assertEquals(EligibilityStatus.BLOCKED, actual.eligibility());
        assertTrue(actual.blockingReasons().contains(BlockingReason.INTEGRITY_DEFECT));
        for (var id : List.of("REQ-INT-02", "REQ-INT-03"))
            assertEquals(RequirementDisposition.UNSATISFIED, actual.outcomes().stream()
                    .filter(o -> o.requirement().value().equals(id)).findFirst().orElseThrow().disposition());
    }

    @Test void unknownAndReaderEvaluationRemainBlocked() throws Exception {
        var actual = evaluator.evaluate(policy, input("<UNKNOWN-SYNTHETIC> '<OUTER %%X>"));
        assertEquals(EligibilityStatus.BLOCKED, actual.eligibility());
        assertTrue(actual.review().findings().stream().anyMatch(f -> f.kind() == ReviewFindingKind.UNCLASSIFIED_CONSTRUCT));
        assertTrue(actual.review().findings().stream().anyMatch(f -> f.kind() == ReviewFindingKind.READER_EVALUATION));
        assertTrue(actual.effects().stream().map(RequirementEffect::finding).distinct().count() < actual.effects().size());
    }

    @Test void equalButIncorrectDigestClaimsBlock() throws Exception {
        var original = input("");
        var s = original.context().observed();
        var wrong = new EvidenceSnapshot(s.source(), s.importer(), s.profile(), s.scope(), Optional.of(new Sha256Digest("f".repeat(64))));
        var actual = evaluator.evaluate(policy, withContext(original, new EligibilityContext(wrong, wrong)));
        assertEquals(EligibilityStatus.BLOCKED, actual.eligibility());
        assertTrue(actual.blockingReasons().contains(BlockingReason.IDENTITY_MISMATCH));
        assertTrue(actual.review().exhaustive());
    }

    @Test void missingDigestClaimBlocks() throws Exception {
        var original = input("");
        var s = original.context().observed();
        var missing = new EvidenceSnapshot(s.source(), s.importer(), s.profile(), s.scope(), Optional.empty());
        assertEquals(EligibilityStatus.BLOCKED, evaluator.evaluate(policy,
                withContext(original, new EligibilityContext(missing, missing))).eligibility());
    }

    @Test void unknownPolicyAndMissingPolicyNeverAuthorize() throws Exception {
        var current = input("");
        var unknown = new PolicyIdentity(policy.consumer(), policy.name(), "2.0.0");
        for (var requested : List.of(Optional.of(unknown), Optional.<PolicyIdentity>empty())) {
            var actual = evaluator.evaluate(requested, current, EligibilityEvaluationLimits.DEFAULT);
            assertEquals(EligibilityStatus.BLOCKED, actual.eligibility());
            assertFalse(actual.accounting().populationEstablished());
            assertTrue(actual.blockingReasons().contains(BlockingReason.UNKNOWN_POLICY));
        }
    }

    @Test void staleAndFabricatedDecisionRejectBeforeConsumer() throws Exception {
        var current = input("");
        var result = evaluator.evaluate(policy, current);
        assertEquals(EligibilityStatus.ELIGIBLE, result.eligibility());
        var changed = input("<OBJECT SENSOR>");
        var calls = new AtomicInteger();
        var gate = new EligibilityGate();
        assertThrows(EligibilityRejectionException.class, () -> gate.execute(policy, changed, result, calls::incrementAndGet));
        var altered = new EligibilityResult(result.requestedPolicy(), result.policy(), result.context(), result.review(),
                result.execution(), result.eligibility(), result.outcomes(), result.effects(), result.accounting(),
                result.blockingReasons(), "Fabricated decision rationale");
        assertThrows(EligibilityRejectionException.class, () -> gate.execute(policy, current, altered, calls::incrementAndGet));
        assertThrows(EligibilityRejectionException.class, () -> gate.execute(policy, current, null, calls::incrementAndGet));
        assertEquals(0, calls.get());
        assertEquals(1, gate.execute(policy, current, result, calls::incrementAndGet).intValue());
    }

    @Test void independentEvaluationBoundsRetainReview() throws Exception {
        var current = input("<UNKNOWN-SYNTHETIC>");
        for (var limits : List.of(
                new EligibilityEvaluationLimits(0, 4194304, 4194304, 4194304),
                new EligibilityEvaluationLimits(1024, 0, 4194304, 4194304),
                new EligibilityEvaluationLimits(1024, 4194304, 0, 4194304),
                new EligibilityEvaluationLimits(1024, 4194304, 4194304, 0))) {
            var actual = evaluator.evaluate(Optional.of(policy), current, limits);
            assertEquals(EligibilityStatus.BLOCKED, actual.eligibility());
            assertEquals(EvaluationExecutionStatus.INCOMPLETE, actual.execution());
            assertTrue(actual.accounting().processing().exhaustedLimit().isPresent());
            assertEquals(20, actual.accounting().pending().size() + actual.outcomes().size());
            assertFalse(actual.review().findings().isEmpty());
        }
    }

    @Test void effectLimitExactAndBelowPreservesPendingRequirement() throws Exception {
        var current = input("<UNKNOWN-SYNTHETIC>");
        var full = evaluator.evaluate(policy, current);
        int count = full.effects().size();
        assertTrue(count > 0);
        var exact = evaluator.evaluate(Optional.of(policy), current, new EligibilityEvaluationLimits(20, 4194304, count, 4194304));
        assertEquals(full, exact);
        var below = evaluator.evaluate(Optional.of(policy), current, new EligibilityEvaluationLimits(20, 4194304, count-1, 4194304));
        assertEquals(EligibilityStatus.BLOCKED, below.eligibility());
        assertEquals(Optional.of(ProcessingAccounting.Limit.EFFECT_COUNT), below.accounting().processing().exhaustedLimit());
        assertFalse(below.accounting().pending().isEmpty());
    }

    @Test void repeatedAndConcurrentEvaluationEquivalent() throws Exception {
        var current = input("<ROUTINE MEASURE ()>");
        var expected = evaluator.evaluate(policy, current);
        assertEquals(expected, new EligibilityEvaluator().evaluate(policy, current));
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Callable<EligibilityResult>>();
            for (int i = 0; i < 12; i++) tasks.add(() -> evaluator.evaluate(policy, current));
            for (var future : executor.invokeAll(tasks)) assertEquals(expected, future.get());
        }
    }

    @Test void semanticallyEquivalentRecognitionPermutationDoesNotChangeDecision() throws Exception {
        var current = input("<ROUTINE MEASURE ()> <OBJECT SENSOR (ACTION MEASURE)>");
        var r = current.recognition().orElseThrow();
        var outcomes = new ArrayList<>(r.outcomes());
        Collections.reverse(outcomes);
        var reordered = new RecognitionResult(r.profile(), r.identity(), r.scope(), outcomes,
                r.upstreamDiagnostics(), r.status(), r.rationale());
        var equivalent = new ReviewAggregationInput(current.context(), current.assessment(), Optional.of(reordered),
                current.semantic(), current.dependency(), current.verificationFailure());
        assertEquals(EvidenceSnapshotBinder.fingerprint(current), EvidenceSnapshotBinder.fingerprint(equivalent));
        assertEquals(evaluator.evaluate(policy, current), evaluator.evaluate(policy, equivalent));
    }

    @Test void exactAndBelowRequirementLimit() throws Exception {
        var current = input("");
        var exact = evaluator.evaluate(Optional.of(policy), current, new EligibilityEvaluationLimits(20, 4194304, 4194304, 4194304));
        assertEquals(EligibilityStatus.ELIGIBLE, exact.eligibility());
        var below = evaluator.evaluate(Optional.of(policy), current, new EligibilityEvaluationLimits(19, 4194304, 4194304, 4194304));
        assertEquals(EligibilityStatus.BLOCKED, below.eligibility());
        assertEquals(19, below.outcomes().size());
        assertEquals(1, below.accounting().pending().size());
    }

    @Test void missingExactStageSlotCannotBeReplacedByCategoryProof() throws Exception {
        var current = input("");
        var a = current.assessment().orElseThrow();
        var outcomes = a.outcomes().stream().filter(o -> !o.id().role().equals("lexical-evidence")).toList();
        var ids = outcomes.stream().map(ObligationOutcome::id).toList();
        var proofs = a.inventory().exhaustiveCategories().stream().map(p ->
                new ObligationInventory.CategoryEvidence(p.kind(), ids.stream().filter(id -> id.kind() == p.kind()).count(), p.evidence())).toList();
        var misleading = new CompletenessAssessment(a.profile(), a.identity(), a.scope(), new ObligationInventory(ids, proofs),
                outcomes, a.upstreamDiagnostics(), a.executionStatus(), a.coverageStatus(), "Missing exact required slot");
        var draft = ReviewAggregationInput.of(current.context(), misleading);
        var digest = EvidenceSnapshotBinder.fingerprint(draft);
        var bound = EvidenceSnapshot.of(a.identity(), a.profile(), a.scope(), digest);
        var result = evaluator.evaluate(policy, withContext(draft, new EligibilityContext(bound, bound)));
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(RequirementDisposition.UNDETERMINED, result.outcomes().stream().filter(o -> o.requirement().value().equals("REQ-STG-02")).findFirst().orElseThrow().disposition());
    }

    @Test void evidenceAndWorkBoundariesAreIndependent() throws Exception {
        var current = input("");
        var complete = evaluator.evaluate(policy, current);
        var counts = complete.accounting().processing();
        for (var limits : List.of(
                new EligibilityEvaluationLimits(20, counts.evidenceVisited()-1, 4194304, 4194304),
                new EligibilityEvaluationLimits(20, 4194304, 4194304, counts.workUnits()-1))) {
            var result = evaluator.evaluate(Optional.of(policy), current, limits);
            assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
            assertEquals(EvaluationExecutionStatus.INCOMPLETE, result.execution());
        }
        assertEquals(EligibilityStatus.ELIGIBLE, evaluator.evaluate(Optional.of(policy), current,
                new EligibilityEvaluationLimits(20, counts.evidenceVisited(), 0, counts.workUnits())).eligibility());
    }

    @Test void missingAssessmentCannotUseMatchingDigestToAuthorize() throws Exception {
        var original = input("");
        var current = new ReviewAggregationInput(original.context(), Optional.empty(), original.recognition(), original.semantic(),
                Optional.empty(), Optional.empty());
        var actual = evaluator.evaluate(policy, current);
        assertEquals(EligibilityStatus.BLOCKED, actual.eligibility());
        assertTrue(actual.review().upstreamCoverage().isEmpty());
    }
}
