package com.acf.zork.parser.source.zil.acceptance;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.completeness.RecognitionResult;
import com.acf.zork.parser.source.zil.review.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

import static com.acf.zork.parser.source.zil.acceptance.EligibilityAcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityDeterminismAcceptanceTest {
    @TempDir Path root;

    @Test void relocatedIndependentlyConstructedPipelineAndManifestPermutationAreEquivalent() throws Exception {
        var first = pipeline(root.resolve("first"), multi(), List.of(ROOT, DEP), List.of(UNUSED));
        var entries = new ArrayList<>(multi().entrySet());
        Collections.reverse(entries);
        var reversed = new LinkedHashMap<SourcePath, String>();
        entries.forEach(e -> reversed.put(e.getKey(), e.getValue()));
        var second = pipeline(root.resolve("second"), reversed, List.of(ROOT, DEP), List.of(UNUSED));
        assertNotSame(first.context().observed(), second.context().observed());
        assertEquals(first.context(), second.context());
        assertEquals(EvidenceSnapshotBinder.fingerprint(first), EvidenceSnapshotBinder.fingerprint(second));
        var decision = evaluate(first);
        assertEquals(EligibilityStatus.ELIGIBLE, decision.eligibility());
        assertEquals(decision, evaluate(second));
        permitted(second, decision);
    }

    @Test void equivalentCollectionAndIdentitySharingPatternsPreserveAccounting() throws Exception {
        var first = single(root, "<ROUTINE MEASURE ()> <OBJECT SENSOR (ACTION MEASURE)>");
        var r = first.recognition().orElseThrow();
        var outcomes = new ArrayList<>(r.outcomes());
        Collections.reverse(outcomes);
        var reordered = new RecognitionResult(r.profile(), r.identity(), r.scope(), outcomes,
                r.upstreamDiagnostics(), r.status(), r.rationale());
        var s = first.context().observed();
        var shared = new ReviewAggregationInput(new EligibilityContext(s, s), first.assessment(),
                Optional.of(reordered), first.semantic(), first.dependency(), Optional.empty());
        assertEquals(first.context(), shared.context());
        assertEquals(EvidenceSnapshotBinder.fingerprint(first), EvidenceSnapshotBinder.fingerprint(shared));
        assertEquals(evaluate(first), evaluate(shared));
        permitted(shared, evaluate(first));
    }

    @Test void sharedEvaluatorConcurrentMixedPopulationDoesNotLeakState() throws Exception {
        var positive = single(root.resolve("positive"), "");
        var negative = single(root.resolve("negative"), "<UNKNOWN-SYNTHETIC>");
        var expectedPositive = evaluate(positive);
        var expectedNegative = evaluate(negative);
        assertEquals(EligibilityStatus.ELIGIBLE, expectedPositive.eligibility());
        assertEquals(EligibilityStatus.BLOCKED, expectedNegative.eligibility());
        var evaluator = new EligibilityEvaluator();
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Callable<EligibilityResult>>();
            for (int i = 0; i < 16; i++) {
                var input = i % 2 == 0 ? positive : negative;
                tasks.add(() -> evaluator.evaluate(POLICY, input));
            }
            var results = executor.invokeAll(tasks);
            for (int i = 0; i < results.size(); i++)
                assertEquals(i % 2 == 0 ? expectedPositive : expectedNegative, results.get(i).get());
        }
        permitted(positive, evaluator.evaluate(POLICY, positive));
        rejected(POLICY, negative, evaluator.evaluate(POLICY, negative));
    }
    @Test void integratedResultsExposeImmutableCollections() throws Exception {
        var input = single(root, "<UNKNOWN-SYNTHETIC>");
        var result = evaluate(input);
        assertFalse(result.review().findings().isEmpty());
        assertFalse(result.outcomes().isEmpty());
        assertFalse(result.effects().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> result.outcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.effects().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.review().evidence().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.review().findings().clear());
        assertEquals(result, evaluate(input));
    }
}
