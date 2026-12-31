package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.completeness.ObligationOutcome;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static com.acf.zork.parser.source.zil.review.ReviewAggregationFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.review.ReviewFindingKind.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewReconciliationTest {
    private final ReviewFindingAggregator aggregator = new ReviewFindingAggregator();

    @Test void recognitionAndAssessmentShareEquivalentAnchors() {
        var o = outcome(READER_CONSTRUCT, 6, "reader-evaluation", RECOGNIZED_UNSUPPORTED);
        List<ObligationOutcome> outcomes = List.of(o);
        var diagnostic = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "Missing target", span(ENTRY, 6));
        List<SourceDiagnostic> diagnostics = List.of(diagnostic);
        var only = aggregator.aggregate(input(outcomes, diagnostics));
        var both = aggregator.aggregate(ReviewAggregationInput.of(MATCHING, assessment(outcomes, diagnostics),
                recognition(outcomes, diagnostics)));
        assertEquals(only.evidence(), both.evidence());
        assertEquals(only.findings(), both.findings());
        assertTrue(both.accounting().evidenceVisited() > only.accounting().evidenceVisited());
        assertTrue(both.exhaustive());
    }

    @Test void contradictoryDispositionsRetainBothPayloads() {
        var accepted = outcome(READER_CONSTRUCT, 4, "reader-evaluation", SUPPORTED);
        var rejected = outcome(READER_CONSTRUCT, 4, "reader-evaluation", RECOGNIZED_UNSUPPORTED);
        var report = aggregator.aggregate(ReviewAggregationInput.of(MATCHING, assessment(List.of(accepted), List.of()),
                recognition(List.of(rejected), List.of())));
        assertFalse(report.exhaustive());
        var contradiction = findings(report, CONTRADICTORY_EVIDENCE).getFirst();
        assertEquals(2, contradiction.evidence().size());
        var retained = report.evidence().stream().filter(EvidenceAnchor.Construct.class::isInstance)
                .map(EvidenceAnchor.Construct.class::cast).map(c -> c.outcome().orElseThrow()).toList();
        assertTrue(retained.containsAll(List.of(accepted, rejected)));
        assertEquals(COMPLETE, report.upstreamCoverage().orElseThrow());
    }

    @Test void missingRecognitionObservationIsVisible() {
        var original = outcome(ACTIVE_TOP_LEVEL_FORM, 5, "form-role", SUPPORTED);
        var report = aggregator.aggregate(ReviewAggregationInput.of(MATCHING,
                assessment(List.of(original), List.of()), recognition(List.of(), List.of())));
        assertFalse(report.exhaustive());
        assertEquals(1, findings(report, MISSING_EVIDENCE).size());
    }

    @Test void diagnosticPopulationMismatchRetainsBothClaimsAndFlagsConflict() {
        var diagnostic = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "Fixture", span(ENTRY, 6));
        var report = aggregator.aggregate(ReviewAggregationInput.of(MATCHING,
                assessment(List.of(), List.of(diagnostic)), recognition(List.of(), List.of())));
        assertFalse(report.exhaustive());
        assertEquals(1, findings(report, CONTRADICTORY_EVIDENCE).size());
        assertEquals(1, findings(report, UNRESOLVED_REFERENCE).size());
    }

    @Test void exactDiagnosticDuplicatesDeduplicateButCountExtraTraversal() {
        var diagnostic = new SemanticDiagnostic(SemanticDiagnosticCode.AMBIGUOUS_REFERENCE, "Fixture", span(ENTRY, 6));
        var once = aggregator.aggregate(input(List.of(), List.of(diagnostic)));
        var twice = aggregator.aggregate(input(List.of(), List.of(diagnostic, diagnostic)));
        assertEquals(once.evidence(), twice.evidence());
        assertEquals(once.findings(), twice.findings());
        assertTrue(twice.accounting().evidenceVisited() > once.accounting().evidenceVisited());
        assertTrue(twice.accounting().workUnits() > once.accounting().workUnits());
    }

    @Test void diagnosticVariantsPreserveBothImmutablePayloads() {
        var a = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "A", span(ENTRY, 6));
        var b = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "B", span(ENTRY, 6));
        var report = aggregator.aggregate(input(List.of(), List.of(a, b)));
        assertEquals(1, findings(report, UNRESOLVED_REFERENCE).size());
        assertEquals(2, findings(report, UNRESOLVED_REFERENCE).getFirst().evidence().size());
        assertEquals(report, aggregator.aggregate(input(List.of(), List.of(b, a))));
    }
    @Test void alternativesHaveOneStableGroupIdentityIndependentOfWordingAndCount() {
        var a = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "A", span(ENTRY, 6));
        var b = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "B", span(ENTRY, 6));
        var c = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "0", span(ENTRY, 6));
        var pair = aggregator.aggregate(input(List.of(), List.of(a, b)));
        var triple = aggregator.aggregate(input(List.of(), List.of(a, b, c)));
        assertEquals(pair.findings(), triple.findings());
        assertEquals(pair.evidence().stream().map(EvidenceAnchor::id).toList(),
                triple.evidence().stream().map(EvidenceAnchor::id).toList());
        var group = triple.evidence().stream().filter(anchor -> anchor instanceof EvidenceAnchor.Stage stage
                && stage.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticAlternatives)
                .map(EvidenceAnchor.Stage.class::cast).findFirst().orElseThrow();
        var alternatives = (EvidenceAnchor.StageObservation.DiagnosticAlternatives) group.observation();
        assertEquals(List.of(c, a, b), alternatives.diagnostics());
        assertThrows(UnsupportedOperationException.class, () -> alternatives.diagnostics().clear());
        var other = new SemanticDiagnostic(SemanticDiagnosticCode.AMBIGUOUS_REFERENCE, "Other", span(ENTRY, 6));
        assertThrows(IllegalArgumentException.class, () ->
                new EvidenceAnchor.StageObservation.DiagnosticAlternatives(List.of(a, other)));
    }

    @Test void verificationFailureConflictingWithCompleteAssessmentCannotBeExhaustive() {
        var failure = new com.acf.zork.parser.source.zil.verification.SourceVerificationFailure(
                com.acf.zork.parser.source.zil.verification.SourceVerificationCode.SOURCE_FILE_NOT_FOUND,
                Optional.of(ENTRY), "Fixture missing file");
        var report = aggregator.aggregate(new ReviewAggregationInput(MATCHING, Optional.of(assessment(List.of(), List.of())),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(
                new com.acf.zork.parser.source.zil.verification.SourceVerificationResult.Failure(List.of(failure)))));
        assertFalse(report.exhaustive());
        assertEquals(1, findings(report, CONTRADICTORY_EVIDENCE).size());
        assertEquals(1, findings(report, UPSTREAM_PREREQUISITE).size());
    }
}
