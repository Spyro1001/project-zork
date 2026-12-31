package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.completeness.ObligationOutcome;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.*;
import static com.acf.zork.parser.source.zil.review.ReviewAggregationFixtures.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewAggregationDeterminismTest {
    private final ReviewFindingAggregator aggregator = new ReviewFindingAggregator();

    @Test void wordingDoesNotDefineIdentityOrClassification() {
        var a = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "Original message", span(ENTRY, 5));
        var b = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "Reworded message", span(ENTRY, 5));
        var first = aggregator.aggregate(input(List.of(), List.of(a)));
        var second = aggregator.aggregate(input(List.of(), List.of(b)));
        assertEquals(first.findings(), second.findings());
        assertEquals(first.evidence().stream().map(EvidenceAnchor::id).toList(),
                second.evidence().stream().map(EvidenceAnchor::id).toList());
        assertNotEquals(first.evidence(), second.evidence());
    }

    @Test void unrelatedObservationDoesNotRenameExistingFinding() {
        var a = outcome(READER_CONSTRUCT, 20, "reader-evaluation", RECOGNIZED_UNSUPPORTED);
        var b = outcome(ACTIVE_TOP_LEVEL_FORM, 1, "form-role", UNCLASSIFIED);
        var first = aggregator.aggregate(input(List.of(a), List.of()));
        var second = aggregator.aggregate(input(List.of(b, a), List.of()));
        assertTrue(second.findings().containsAll(first.findings()));
    }

    @Test void permutationsIncludingBoundedResultsAndSharedConcurrentInvocations() throws Exception {
        List<ObligationOutcome> originals = List.of(
                outcome(READER_CONSTRUCT, 5, "reader-evaluation", RECOGNIZED_UNSUPPORTED),
                outcome(ACTIVE_TOP_LEVEL_FORM, 5, "form-role", UNCLASSIFIED),
                outcome(READER_CONSTRUCT, 8, "reader-evaluation", RECOGNIZED_UNSUPPORTED));
        List<SourceDiagnostic> diagnostics = List.of(
                new SemanticDiagnostic(SemanticDiagnosticCode.AMBIGUOUS_REFERENCE, "B", span(ENTRY, 5)),
                new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "A", span(ENTRY, 5)),
                new SemanticDiagnostic(SemanticDiagnosticCode.AMBIGUOUS_REFERENCE, "A", span(ENTRY, 5)));
        var budgets = List.of(ReviewAggregationLimits.DEFAULT, new ReviewAggregationLimits(100, 10, 3, 1000),
                new ReviewAggregationLimits(6, 100, 100, 1000), new ReviewAggregationLimits(100, 100, 100, 30));
        try (var executor = Executors.newFixedThreadPool(4)) {
            for (var budget : budgets) {
                var expected = aggregator.aggregate(input(originals, diagnostics), budget);
                var tasks = new ArrayList<Callable<ReviewReport>>();
                for (int seed = 0; seed < 16; seed++) {
                    var a = new ArrayList<>(originals);
                    var b = new ArrayList<>(diagnostics);
                    Collections.shuffle(a, new Random(seed));
                    Collections.shuffle(b, new Random(seed));
                    tasks.add(() -> aggregator.aggregate(input(a, b), budget));
                }
                for (var result : executor.invokeAll(tasks)) {
                    assertEquals(expected, result.get());
                    assertEquals(expected.hashCode(), result.get().hashCode());
                }
            }
        }
    }

    @Test void canonicalKeyEncodingCannotConfuseDelimitedComponents() {
        assertNotEquals(ReviewKeys.key("a", "b:c"), ReviewKeys.key("a:b", "c"));
        assertNotEquals(ReviewKeys.digest("\uD800"), ReviewKeys.digest("\uD801"));
        assertNotEquals(ReviewKeys.digest("a"), ReviewKeys.digest("a\0"));
    }
}
