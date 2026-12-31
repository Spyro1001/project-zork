package com.acf.zork.parser.source.zil.review;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewAggregationFixtures.*;
import static com.acf.zork.parser.source.zil.review.ProcessingAccounting.Limit.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewAggregationLimitsTest {
    private final ReviewFindingAggregator aggregator = new ReviewFindingAggregator();
    private final ReviewAggregationInput fixture = input(List.of(
            outcome(READER_CONSTRUCT, 3, "reader-evaluation", RECOGNIZED_UNSUPPORTED),
            outcome(ACTIVE_TOP_LEVEL_FORM, 6, "form-role", UNCLASSIFIED)), List.of());

    @ParameterizedTest @EnumSource(value = ProcessingAccounting.Limit.class, names = {
            "EVIDENCE_TRAVERSAL", "EVIDENCE_COUNT", "FINDING_COUNT", "EVALUATION_WORK"})
    void exactBudgetAndBoundaries(ProcessingAccounting.Limit limit) {
        var full = aggregator.aggregate(fixture);
        assertEquals(20, full.accounting().evidenceVisited());
        assertEquals(16, full.evidence().size());
        assertEquals(2, full.findings().size());
        long required = switch (limit) {
            case EVIDENCE_TRAVERSAL -> full.accounting().evidenceVisited();
            case EVIDENCE_COUNT -> full.evidence().size();
            case FINDING_COUNT -> full.findings().size();
            case EVALUATION_WORK -> full.accounting().workUnits();
            default -> throw new AssertionError(limit);
        };
        for (long available : new long[]{0, 1, required - 1, required, required + 1}) {
            var allowance = new ReviewAggregationLimits(limit == EVIDENCE_TRAVERSAL ? available : 10000,
                    limit == EVIDENCE_COUNT ? (int) available : 10000,
                    limit == FINDING_COUNT ? (int) available : 10000,
                    limit == EVALUATION_WORK ? available : 10000);
            var report = aggregator.aggregate(fixture, allowance);
            assertEquals(report, aggregator.aggregate(fixture, allowance));
            assertTrue(report.accounting().evidenceVisited() <= allowance.maxEvidenceVisited());
            assertTrue(report.accounting().workUnits() <= allowance.maxWorkUnits());
            assertTrue(report.evidence().size() <= allowance.maxEvidenceAnchors());
            assertTrue(report.findings().size() <= allowance.maxFindings());
            if (available >= required) {
                assertEquals(full, report);
            } else {
                assertFalse(report.exhaustive());
                assertEquals(EvaluationExecutionStatus.INCOMPLETE, report.execution());
                assertEquals(Optional.of(limit), report.accounting().exhaustedLimit());
                Set<EvidenceId> ids = new HashSet<>();
                report.evidence().forEach(a -> ids.add(a.id()));
                report.findings().forEach(f -> assertTrue(ids.containsAll(f.evidence())));
            }
        }
    }

    @Test void alreadyEstablishedFindingSurvivesLaterFindingLimit() {
        var report = aggregator.aggregate(fixture, new ReviewAggregationLimits(1000, 1000, 1, 1000));
        assertEquals(1, report.findings().size());
        assertFalse(report.exhaustive());
        assertEquals(Optional.of(FINDING_COUNT), report.accounting().exhaustedLimit());
    }

    @Test void negativeLimitsRejectedIndependently() {
        assertThrows(IllegalArgumentException.class, () -> new ReviewAggregationLimits(-1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ReviewAggregationLimits(0, -1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ReviewAggregationLimits(0, 0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ReviewAggregationLimits(0, 0, 0, -1));
    }
}
