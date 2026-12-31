package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.include.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewFindingKind.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewAggregationIntegrationTest {
    @TempDir Path root;

    private ReviewReport review(String text) throws Exception {
        var semantic = RecognitionFixtures.success(root, text);
        var recognition = new UnsupportedConstructRecognizer().recognize(semantic);
        var assessment = new CompletenessAssessor().assess(semantic, recognition);
        var observed = EvidenceSnapshot.of(assessment.identity(), assessment.profile(), assessment.scope(),
                new Sha256Digest("1".repeat(64))); // synthetic claim; not a verified digest
        var input = new ReviewAggregationInput(new EligibilityContext(observed, observed), Optional.of(assessment),
                Optional.of(recognition), Optional.of(semantic), Optional.empty(), Optional.empty());
        var report = new ReviewFindingAggregator().aggregate(input);
        assertEquals(UpstreamCoverage.from(assessment), report.upstreamCoverage().orElseThrow());
        assertTrue(report.exhaustive(), report.rationale());
        assertEquals(EvaluationExecutionStatus.COMPLETE, report.execution());
        assertTrue(report.evidence().stream().filter(EvidenceAnchor.Construct.class::isInstance)
                .map(EvidenceAnchor.Construct.class::cast).map(c -> c.outcome().orElseThrow())
                .toList().containsAll(assessment.outcomes()));
        var ids = new HashSet<EvidenceId>();
        report.evidence().forEach(a -> ids.add(a.id()));
        report.findings().forEach(f -> assertTrue(ids.containsAll(f.evidence())));
        return report;
    }

    @Test void completeCoverageWithIndependentIntegrityDefects() throws Exception {
        var report = review("<ROUTINE CHECK ()> <ROUTINE CHECK ()> <OBJECT DEVICE (ACTION CHECK)> <OBJECT TOOL (ACTION ABSENT)>");
        assertEquals(LanguageCoverageStatus.COMPLETE, report.upstreamCoverage().orElseThrow().coverage());
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == DUPLICATE_DECLARATION));
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == AMBIGUOUS_REFERENCE));
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == UNRESOLVED_REFERENCE));
    }

    @Test void unclassifiedPotentialMacroAndConditionalRemainUnclassified() throws Exception {
        var report = review("<DEFMAC SYNTH () <WORK>> <COND (<TEST> <WORK>)>");
        assertEquals(LanguageCoverageStatus.PARTIAL, report.upstreamCoverage().orElseThrow().coverage());
        assertEquals(2, report.findings().stream().filter(f -> f.kind() == UNCLASSIFIED_CONSTRUCT).count());
        assertFalse(report.findings().stream().anyMatch(f -> f.kind() == MACRO_REVIEW || f.kind() == CONDITIONAL_COMPILATION));
    }

    @Test void readerPrecedenceAndComputedEvidenceRetained() throws Exception {
        var report = review("'<OUTER %%X> ;<OBJECT INERT> <OBJECT DEVICE (ACTION <COMPUTE>)>");
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == READER_EVALUATION));
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == JUSTIFIED_EXCLUSION));
        // The original semantic annotation, not a guessed runtime value, is preserved.
        assertTrue(report.evidence().stream().filter(EvidenceAnchor.Construct.class::isInstance)
                .map(EvidenceAnchor.Construct.class::cast).flatMap(c -> c.outcome().stream())
                .flatMap(o -> o.evidence().stream()).flatMap(e -> e.semanticEvidence().stream())
                .anyMatch(e -> e instanceof SemanticEvidence.Expression expression
                        && expression.value().kind() == ExpressionKind.COMPUTED));
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == COMPUTED_EXPRESSION));
    }

    @Test void emptySourceReviewIsExhaustiveWithPositiveEvidence() throws Exception {
        var report = review("");
        assertEquals(LanguageCoverageStatus.COMPLETE, report.upstreamCoverage().orElseThrow().coverage());
        assertTrue(report.findings().isEmpty());
        assertFalse(report.evidence().isEmpty());
    }
    @Test void interruptedDependencyPipelineRetainsOriginalMissingTarget() throws Exception {
        var dependency = assertInstanceOf(IncludeResolutionResult.Failure.class,
                RecognitionFixtures.resolve(root, Map.of(CoverageFixtures.ROOT.value(), "<INSERT-FILE \"missing\">")));
        var recognition = new UnsupportedConstructRecognizer().recognize(dependency);
        var assessment = new CompletenessAssessor().assess(dependency, recognition);
        var observed = EvidenceSnapshot.of(assessment.identity(), assessment.profile(), assessment.scope(),
                new Sha256Digest("1".repeat(64)));
        var report = new ReviewFindingAggregator().aggregate(new ReviewAggregationInput(
                new EligibilityContext(observed, observed), Optional.of(assessment), Optional.of(recognition),
                Optional.empty(), Optional.of(dependency), Optional.empty()));
        assertFalse(report.exhaustive());
        assertEquals(UpstreamCoverage.from(assessment), report.upstreamCoverage().orElseThrow());
        assertTrue(report.evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Stage s
                && s.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticFinding diagnostic
                && diagnostic.diagnostic() instanceof IncludeDiagnostic include && include.missingTarget().isPresent()));
        assertTrue(report.evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Construct c
                && c.obligation().location() instanceof CoverageLocation.PrerequisiteLocation location
                && location.sourcePath().isPresent() && c.span().isEmpty()));
    }

    @Test void recognitionWithoutAssessmentCannotClaimExhaustiveReview() throws Exception {
        var semantic = RecognitionFixtures.success(root, "<UNKNOWN-SYNTHETIC>");
        var recognition = new UnsupportedConstructRecognizer().recognize(semantic);
        var observed = EvidenceSnapshot.of(recognition.identity(), recognition.profile(), recognition.scope(),
                new Sha256Digest("1".repeat(64)));
        var report = new ReviewFindingAggregator().aggregate(new ReviewAggregationInput(
                new EligibilityContext(observed, observed), Optional.empty(), Optional.of(recognition),
                Optional.of(semantic), Optional.empty(), Optional.empty()));
        assertEquals(EvaluationExecutionStatus.COMPLETE, report.execution());
        assertFalse(report.exhaustive());
        assertTrue(report.upstreamCoverage().isEmpty());
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == UNCLASSIFIED_CONSTRUCT));
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == MISSING_EVIDENCE));
    }
}
