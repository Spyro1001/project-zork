package com.acf.zork.parser.source.zil.acceptance;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Path;
import java.util.*;

import static com.acf.zork.parser.source.zil.acceptance.EligibilityAcceptanceSource.*;
import static com.acf.zork.parser.source.zil.review.ProcessingAccounting.Limit.*;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityResourceAcceptanceTest {
    @TempDir Path root;

    @Test void upstreamRecognitionExhaustionRetainsUncertaintyAndRecovery() throws Exception {
        var current = single(root, "<ROUTINE MEASURE ()>");
        var semantic = current.semantic().orElseThrow();
        var recognition = new UnsupportedConstructRecognizer().recognize(semantic, new RecognitionLimits(0, 0, 0));
        assertFalse(recognition.completed());
        var assessment = new CompletenessAssessor().assess(semantic, recognition);
        var input = interrupted(assessment, recognition, Optional.of(semantic), current.dependency().orElseThrow());
        var evaluator = new EligibilityEvaluator();
        var result = evaluator.evaluate(POLICY, input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, result.review().upstreamCoverage().orElseThrow().coverage());
        assertFalse(result.review().exhaustive());
        rejected(POLICY, input, result);
        var recovered = evaluator.evaluate(POLICY, current);
        assertEquals(EligibilityStatus.ELIGIBLE, recovered.eligibility());
        permitted(current, recovered);
    }

    @ParameterizedTest
    @EnumSource(value = ProcessingAccounting.Limit.class, names = {"EVIDENCE_TRAVERSAL", "EVIDENCE_COUNT", "FINDING_COUNT", "EVALUATION_WORK"})
    void aggregationBoundariesOnRealProducerEvidence(ProcessingAccounting.Limit limit) throws Exception {
        var input = single(root, "<UNKNOWN-ONE> <UNKNOWN-TWO>");
        var aggregator = new ReviewFindingAggregator();
        var full = aggregator.aggregate(input);
        assertTrue(full.exhaustive());
        long required = switch (limit) {
            case EVIDENCE_TRAVERSAL -> full.accounting().evidenceVisited();
            case EVIDENCE_COUNT -> full.evidence().size();
            case FINDING_COUNT -> full.findings().size();
            case EVALUATION_WORK -> full.accounting().workUnits();
            default -> throw new AssertionError(limit);
        };
        assertTrue(required > 0);
        var d = ReviewAggregationLimits.DEFAULT;
        for (long allowance : new long[]{0, required - 1, required}) {
            var limits = new ReviewAggregationLimits(
                    limit == EVIDENCE_TRAVERSAL ? allowance : d.maxEvidenceVisited(),
                    limit == EVIDENCE_COUNT ? Math.toIntExact(allowance) : d.maxEvidenceAnchors(),
                    limit == FINDING_COUNT ? Math.toIntExact(allowance) : d.maxFindings(),
                    limit == EVALUATION_WORK ? allowance : d.maxWorkUnits());
            var report = aggregator.aggregate(input, limits);
            if (allowance == required) {
                assertEquals(full, report);
            } else {
                assertEquals(EvaluationExecutionStatus.INCOMPLETE, report.execution());
                assertFalse(report.exhaustive());
                assertEquals(Optional.of(limit), report.accounting().exhaustedLimit());
                var anchors = new HashSet<EvidenceId>();
                report.evidence().forEach(a -> anchors.add(a.id()));
                report.findings().forEach(f -> assertTrue(anchors.containsAll(f.evidence())));
                if (limit == FINDING_COUNT && allowance > 0) assertFalse(report.findings().isEmpty());
            }
        }
        assertEquals(full, aggregator.aggregate(input));
        // The evaluator owns aggregation with its default limits; custom reports are not authorization inputs.
        rejected(POLICY, input, evaluate(input));
    }

    @ParameterizedTest
    @EnumSource(value = ProcessingAccounting.Limit.class, names = {"REQUIREMENT_COUNT", "EVIDENCE_TRAVERSAL", "EFFECT_COUNT", "EVALUATION_WORK"})
    void exactBelowAndZeroEvaluationBoundsPreserveReviewAndPendingSlots(ProcessingAccounting.Limit limit) throws Exception {
        var input = single(root, "<UNKNOWN-ONE> <UNKNOWN-TWO>");
        var evaluator = new EligibilityEvaluator();
        var full = evaluator.evaluate(POLICY, input);
        long required = switch (limit) {
            case REQUIREMENT_COUNT -> 20;
            case EVIDENCE_TRAVERSAL -> full.accounting().processing().evidenceVisited();
            case EFFECT_COUNT -> full.effects().size();
            case EVALUATION_WORK -> full.accounting().processing().workUnits();
            default -> throw new AssertionError(limit);
        };
        assertTrue(required > 0);
        var d = EligibilityEvaluationLimits.DEFAULT;
        for (long allowance : new long[]{0, required - 1, required}) {
            var limits = new EligibilityEvaluationLimits(
                    limit == REQUIREMENT_COUNT ? allowance : d.maxRequirements(),
                    limit == EVIDENCE_TRAVERSAL ? allowance : d.maxEvidenceVisited(),
                    limit == EFFECT_COUNT ? allowance : d.maxEffects(),
                    limit == EVALUATION_WORK ? allowance : d.maxWorkUnits());
            var result = evaluator.evaluate(Optional.of(POLICY), input, limits);
            assertEquals(full.review(), result.review());
            assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
            partition(result);
            links(result);
            if (allowance == required) assertEquals(full, result);
            else {
                assertEquals(EvaluationExecutionStatus.INCOMPLETE, result.execution());
                assertEquals(Optional.of(limit), result.accounting().processing().exhaustedLimit());
                assertFalse(result.accounting().pending().isEmpty());
            }
            rejected(POLICY, input, result);
        }
        assertEquals(full, evaluator.evaluate(POLICY, input));
    }
}
