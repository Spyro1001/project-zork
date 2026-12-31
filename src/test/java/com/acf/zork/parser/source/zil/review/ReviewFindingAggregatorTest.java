package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.verification.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.*;

import static com.acf.zork.parser.source.zil.review.ReviewAggregationFixtures.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.review.ReviewFindingKind.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewFindingAggregatorTest {
    private final ReviewFindingAggregator aggregator = new ReviewFindingAggregator();

    @ParameterizedTest @EnumSource(ConstructDisposition.class)
    void dispositionMappingPreservesExactOutcome(ConstructDisposition disposition) {
        var original = outcome(ACTIVE_TOP_LEVEL_FORM, 5, "form-role", disposition);
        var report = aggregator.aggregate(input(List.of(original), List.of()));
        assertTrue(report.exhaustive());
        assertEquals(EvaluationExecutionStatus.COMPLETE, report.execution());
        var construct = report.evidence().stream().filter(EvidenceAnchor.Construct.class::isInstance)
                .map(EvidenceAnchor.Construct.class::cast).findFirst().orElseThrow();
        assertSame(original, construct.outcome().orElseThrow());
        assertEquals(original.id().location().sourcePath(), construct.sourcePath());
        switch (disposition) {
            case SUPPORTED -> assertTrue(report.findings().isEmpty());
            case RECOGNIZED_UNSUPPORTED -> assertEquals(1, findings(report, UNSUPPORTED_CAPABILITY).size());
            case UNCLASSIFIED -> assertEquals(1, findings(report, UNCLASSIFIED_CONSTRUCT).size());
            case OUT_OF_SCOPE, SUPPRESSED -> assertEquals(1, findings(report, JUSTIFIED_EXCLUSION).size());
        }
    }

    @ParameterizedTest @EnumSource(value = SemanticDiagnosticCode.class,
            names = {"DUPLICATE_DECLARATION", "AMBIGUOUS_REFERENCE", "UNRESOLVED_REFERENCE"})
    void integrityFindingDoesNotChangeCoverage(SemanticDiagnosticCode code) {
        var diagnostic = new SemanticDiagnostic(code, "Original independently supplied diagnostic", span(ENTRY, 5));
        var report = aggregator.aggregate(input(List.of(outcome(SYMBOLIC_REFERENCE, 5, "reference.ROUTINE", SUPPORTED)),
                List.of(diagnostic)));
        assertTrue(report.exhaustive());
        assertEquals(COMPLETE, report.upstreamCoverage().orElseThrow());
        assertEquals(1, report.findings().size());
        assertEquals(code.name(), report.findings().getFirst().kind().name());
        var anchor = assertInstanceOf(EvidenceAnchor.Integrity.class, report.evidence().stream()
                .filter(a -> a.id().equals(report.findings().getFirst().primaryEvidence())).findFirst().orElseThrow());
        assertSame(diagnostic, anchor.diagnostic());
    }

    @Test void positiveAndExplicitEmptyCategoryProofsAreRetained() {
        var report = aggregator.aggregate(input(List.of(), List.of()));
        assertTrue(report.exhaustive());
        assertTrue(report.findings().isEmpty());
        assertEquals(CoverageObligationKind.values().length, report.evidence().stream()
                .filter(a -> a instanceof EvidenceAnchor.Stage s
                         && s.observation() instanceof EvidenceAnchor.StageObservation.Population).count());
        assertEquals(0, report.accounting().requirementsVisited());
        assertThrows(UnsupportedOperationException.class, () -> report.evidence().clear());
        assertThrows(UnsupportedOperationException.class, () -> report.findings().clear());
    }

    @Test void unknownPopulationAndMissingOutcomeAreNotEmptyProof() {
        var original = outcome(READER_CONSTRUCT, 5, "reader-evaluation", RECOGNIZED_UNSUPPORTED);
        var assessment = new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IMPORT, SCOPE,
                new ObligationInventory(List.of(original.id()), List.of()), List.of(), List.of(),
                AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED, "Original incomplete status");
        var report = aggregator.aggregate(ReviewAggregationInput.of(MATCHING, assessment));
        assertEquals(EvaluationExecutionStatus.COMPLETE, report.execution());
        assertFalse(report.exhaustive());
        assertEquals(UpstreamCoverage.from(assessment), report.upstreamCoverage().orElseThrow());
        assertTrue(report.evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Construct c
                && c.obligation().equals(original.id()) && c.outcome().isEmpty()));
        assertFalse(findings(report, MISSING_EVIDENCE).isEmpty());
        assertFalse(findings(report, UPSTREAM_PREREQUISITE).isEmpty());
    }

    @Test void noAssessmentAndVerificationFailureRetainAvailableEvidence() {
        var failure = new SourceVerificationFailure(SourceVerificationCode.SOURCE_FILE_NOT_FOUND,
                Optional.of(ENTRY), "Fixture missing file");
        var report = aggregator.aggregate(new ReviewAggregationInput(MATCHING, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.of(new SourceVerificationResult.Failure(List.of(failure)))));
        assertEquals(EvaluationExecutionStatus.COMPLETE, report.execution());
        assertFalse(report.exhaustive());
        assertTrue(report.upstreamCoverage().isEmpty());
        var anchor = report.evidence().stream().filter(a -> a instanceof EvidenceAnchor.Stage s
                && s.observation() instanceof EvidenceAnchor.StageObservation.VerificationFailure).findFirst().orElseThrow();
        assertTrue(anchor.span().isEmpty());
        assertTrue(anchor.spanUnavailableReason().isPresent());
        assertSame(failure, ((EvidenceAnchor.StageObservation.VerificationFailure)
                ((EvidenceAnchor.Stage) anchor).observation()).failure());
    }

    @Test void readerEvaluationRolePreservedWithoutReadingSource() {
        var original = outcome(READER_CONSTRUCT, 5, "reader-evaluation", RECOGNIZED_UNSUPPORTED);
        var report = aggregator.aggregate(input(List.of(original), List.of()));
        assertEquals(1, findings(report, READER_EVALUATION).size());
        assertTrue(findings(report, UNSUPPORTED_CAPABILITY).isEmpty());
    }

    @Test void independentColocatedObservationsRemainDistinct() {
        var outcomes = List.<ObligationOutcome>of(
                outcome(ACTIVE_TOP_LEVEL_FORM, 5, "form-role", UNCLASSIFIED),
                outcome(READER_CONSTRUCT, 5, "reader-evaluation", RECOGNIZED_UNSUPPORTED),
                outcome(READER_CONSTRUCT, 6, "reader-evaluation", RECOGNIZED_UNSUPPORTED));
        var diagnostic = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE,
                "Independent integrity", span(ENTRY, 5));
        var report = aggregator.aggregate(input(outcomes, List.of(diagnostic)));
        assertEquals(4, report.findings().size());
        assertEquals(4, report.findings().stream().map(ReviewFinding::id).distinct().count());
        assertEquals(2, findings(report, READER_EVALUATION).size());
    }

    @Test void absentAndMismatchedClaimsAreNotSilentlyReplaced() {
        var report = aggregator.aggregate(ReviewAggregationInput.of(new EligibilityContext(SNAPSHOT, MISSING),
                assessment(List.of(), List.of())));
        assertFalse(report.exhaustive());
        assertEquals(MISSING, report.observed());
        assertEquals(1, findings(report, MISSING_EVIDENCE).size());
        var mismatch = new EvidenceSnapshot(SNAPSHOT.source(), SNAPSHOT.importer(), SNAPSHOT.profile(), SNAPSHOT.scope(),
                Optional.of(new com.acf.zork.parser.source.zil.manifest.Sha256Digest("9".repeat(64))));
        var changed = aggregator.aggregate(ReviewAggregationInput.of(new EligibilityContext(SNAPSHOT, mismatch),
                assessment(List.of(), List.of())));
        assertFalse(changed.exhaustive());
        assertEquals(1, findings(changed, IDENTITY_MISMATCH).size());
    }

    @Test void actualProducerIdentityContradictsCallerClaim() {
        var wrong = new EvidenceSnapshot(SNAPSHOT.source(), Optional.empty(),
                SNAPSHOT.profile(), SNAPSHOT.scope(), SNAPSHOT.evidenceDigest());
        var report = aggregator.aggregate(ReviewAggregationInput.of(new EligibilityContext(wrong, wrong),
                assessment(List.of(), List.of())));
        assertFalse(report.exhaustive());
        assertTrue(report.evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Stage s
                && s.observation() instanceof EvidenceAnchor.StageObservation.Population
                && a.snapshot().importer().equals(Optional.of(TOOL))));
        assertTrue(report.evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Identity i
                && i.field() == EvidenceAnchor.IdentityField.IMPORTER && !i.fieldMatches()));
    }

    @Test void failedAssessmentDoesNotBecomeFailedAggregation() {
        var assessment = new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IMPORT, SCOPE,
                new ObligationInventory(List.of(), List.of()), List.of(), List.of(),
                AssessmentExecutionStatus.FAILED, LanguageCoverageStatus.UNDETERMINED, "Original failure");
        var report = aggregator.aggregate(ReviewAggregationInput.of(MATCHING, assessment));
        assertEquals(EvaluationExecutionStatus.COMPLETE, report.execution());
        assertFalse(report.exhaustive());
        assertEquals(AssessmentExecutionStatus.FAILED, report.upstreamCoverage().orElseThrow().execution());
    }
}
