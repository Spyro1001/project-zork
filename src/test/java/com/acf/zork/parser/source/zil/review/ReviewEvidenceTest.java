package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.verification.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewEvidenceTest {
    @ParameterizedTest
    @EnumSource(ReviewFindingKind.class)
    void findingCategoriesArePolicyNeutral(ReviewFindingKind kind) {
        var f = finding(new FindingId("finding"), kind, PROOF_ID);
        assertEquals(kind, f.kind());
        assertEquals(List.of(PROOF_ID), f.evidence());
    }

    @Test
    void preservesOriginalConstructOutcomeAndOccurrence() {
        var anchor = unsupported(SNAPSHOT);
        assertEquals(ENTRY, anchor.sourcePath().orElseThrow());
        assertEquals(span(ENTRY, 5), anchor.span().orElseThrow());
        assertTrue(anchor.spanUnavailableReason().isEmpty());
        var outcome = (ObligationOutcome.Classified) anchor.outcome().orElseThrow();
        assertEquals(ConstructDisposition.RECOGNIZED_UNSUPPORTED, outcome.disposition());
        assertEquals(anchor.obligation(), outcome.id());
        assertEquals("unsupported", anchor.obligation().role());
        assertEquals(IMPORT, outcome.evidence().getFirst().identity());
        var pending = new EvidenceAnchor.Construct(anchor.id(), SNAPSHOT, anchor.obligation(), Optional.empty());
        assertTrue(pending.outcome().isEmpty());
        assertEquals(anchor.span(), pending.span());
        assertThrows(IllegalArgumentException.class, () -> new EvidenceAnchor.Construct(anchor.id(), SNAPSHOT,
                anchor.obligation(), supported(SNAPSHOT).outcome()));
    }

    @ParameterizedTest
    @EnumSource(value = SemanticDiagnosticCode.class, names = {"DUPLICATE_DECLARATION", "AMBIGUOUS_REFERENCE", "UNRESOLVED_REFERENCE"})
    void integrityRetainsIndependentExactDiagnostic(SemanticDiagnosticCode code) {
        var diagnostic = new SemanticDiagnostic(code, "Original diagnostic", span(ENTRY, 2));
        var integrity = new EvidenceAnchor.Integrity(new EvidenceId(code.name()), SNAPSHOT, diagnostic, Optional.empty());
        assertSame(diagnostic, integrity.diagnostic());
        assertEquals(code, integrity.diagnostic().code());
        assertEquals(DiagnosticSeverity.WARNING, integrity.diagnostic().severity());
        assertEquals(diagnostic.span(), integrity.span().orElseThrow());
    }

    @Test
    void stageIdentityAndPolicyAnchorsDoNotFabricateSpans() {
        var sourceFailure = new SourceVerificationFailure(SourceVerificationCode.SOURCE_FILE_NOT_FOUND,
                Optional.of(SECOND), "Original unavailable file");
        var failure = new EvidenceAnchor.Stage(new EvidenceId("source-failed"), MISSING,
                new EvidenceAnchor.StageObservation.VerificationFailure(sourceFailure));
        assertEquals(AnalysisStage.SOURCE_IDENTITY, failure.analysisStage().orElseThrow());
        assertEquals(Optional.of(SECOND), failure.sourcePath());
        assertTrue(failure.span().isEmpty());
        assertTrue(failure.spanUnavailableReason().isPresent());
        assertSame(sourceFailure, ((EvidenceAnchor.StageObservation.VerificationFailure) failure.observation()).failure());
        var identity = new EvidenceAnchor.Identity(new EvidenceId("identity"), new EligibilityContext(SNAPSHOT, MISSING),
                EvidenceAnchor.IdentityField.EVIDENCE_DIGEST);
        var policy = new EvidenceAnchor.Policy(new EvidenceId("policy"), SNAPSHOT, POLICY_ID, CAPABILITY_REQ,
                Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION));
        for (var anchor : List.of(identity, policy)) {
            assertTrue(anchor.sourcePath().isEmpty());
            assertTrue(anchor.span().isEmpty());
            assertTrue(anchor.spanUnavailableReason().isPresent());
        }
        assertTrue(proof(SNAPSHOT).span().isEmpty());
    }

    @ParameterizedTest
    @EnumSource(EvidenceAnchor.IdentityField.class)
    void independentlyMatchingIdentityFieldsRemainVisible(EvidenceAnchor.IdentityField field) {
        var partial = new EligibilityContext(SNAPSHOT, MISSING);
        var anchor = new EvidenceAnchor.Identity(new EvidenceId("field"), partial, field);
        assertEquals(field != EvidenceAnchor.IdentityField.EVIDENCE_DIGEST, anchor.fieldMatches());
        assertFalse(partial.fullyMatching());
    }

    @Test
    void stageDiagnosticRetainsCodeAndStageWithoutAcceptingMutableImplementations() {
        var diagnostic = new Diagnostic(DiagnosticCode.UNKNOWN_CHARACTER, "Original lexical finding", span(ENTRY, 0));
        var stage = new EvidenceAnchor.Stage(new EvidenceId("lexical"), SNAPSHOT,
                new EvidenceAnchor.StageObservation.DiagnosticFinding(diagnostic));
        assertEquals(AnalysisStage.LEXICAL, stage.analysisStage().orElseThrow());
        assertEquals(diagnostic.span(), stage.span().orElseThrow());
        assertSame(diagnostic, ((EvidenceAnchor.StageObservation.DiagnosticFinding) stage.observation()).diagnostic());
        SourceDiagnostic unknown = new SourceDiagnostic() {
            @Override public SourceSpan span() { return diagnostic.span(); }
            @Override public DiagnosticSeverity severity() { return DiagnosticSeverity.ERROR; }
            @Override public String message() { return "Custom implementation"; }
        };
        assertThrows(IllegalArgumentException.class, () -> new EvidenceAnchor.StageObservation.DiagnosticFinding(unknown));
    }

    @Test
    void originalPopulationProofRetained() {
        var category = new ObligationInventory.CategoryEvidence(CoverageObligationKind.READER_CONSTRUCT, 0,
                coverageEvidence(new CoverageLocation.PrerequisiteLocation(AnalysisStage.COMPLETENESS, Optional.empty()),
                        AnalysisStage.COMPLETENESS));
        var population = new EvidenceAnchor.Stage(new EvidenceId("population"), SNAPSHOT,
                new EvidenceAnchor.StageObservation.Population(category));
        assertSame(category, ((EvidenceAnchor.StageObservation.Population) population.observation()).proof());
        assertTrue(population.span().isEmpty());
    }

    @Test
    void stageProofRejectsOriginContradiction() {
        var other = new com.acf.zork.parser.source.zil.ToolIdentity(TOOL.name(), "1.0.1", TOOL.implementationRevision());
        var incorrect = new EvidenceSnapshot(SNAPSHOT.source(), Optional.of(other), SNAPSHOT.profile(),
                SNAPSHOT.scope(), SNAPSHOT.evidenceDigest());
        assertThrows(IllegalArgumentException.class, () -> proof(incorrect));
        assertThrows(IllegalArgumentException.class, () -> supported(incorrect));
        assertThrows(IllegalArgumentException.class, () -> new EvidenceAnchor.StageObservation.Unavailable(
                AnalysisStage.COMPLETENESS, Optional.empty(), BlockingReason.INTEGRITY_DEFECT, "Wrong reason"));
    }

    @Test
    void canonicalOrderUsesDiscoveryAndRetainsIndependentCoLocatedFindings() {
        var first = supported(SNAPSHOT);
        var later = construct(new EvidenceId("other-document"), SNAPSHOT, SECOND, 0, "second", ConstructDisposition.SUPPORTED);
        var gap = construct(new EvidenceId("co-located"), SNAPSHOT, ENTRY, 3, "another-role", ConstructDisposition.RECOGNIZED_UNSUPPORTED);
        var a = finding(new FindingId("first"), ReviewFindingKind.COMPUTED_EXPRESSION, first.id());
        var b = finding(new FindingId("second"), ReviewFindingKind.UNSUPPORTED_CAPABILITY, gap.id());
        var c = finding(new FindingId("third"), ReviewFindingKind.MACRO_REVIEW, gap.id());
        var d = finding(new FindingId("last"), ReviewFindingKind.READER_EVALUATION, later.id());
        var input = new ArrayList<EvidenceAnchor>(List.of(later, first, gap, proof(SNAPSHOT)));
        var findings = new ArrayList<>(List.of(d, c, a, b));
        var expected = report(SNAPSHOT, input, findings);
        assertEquals(List.of(gap.id(), first.id(), later.id(), PROOF_ID), expected.evidence().stream().map(EvidenceAnchor::id).toList());
        assertEquals(List.of(b.id(), c.id(), a.id(), d.id()), expected.findings().stream().map(ReviewFinding::id).toList());
        for (int seed = 0; seed < 20; seed++) {
            Collections.shuffle(input, new Random(seed));
            Collections.shuffle(findings, new Random(seed));
            var actual = report(SNAPSHOT, input, findings);
            assertEquals(expected, actual);
            assertEquals(expected.hashCode(), actual.hashCode());
        }
        input.clear();
        findings.clear();
        assertEquals(4, expected.evidence().size());
        assertEquals(4, expected.findings().size());
        assertThrows(UnsupportedOperationException.class, () -> expected.evidence().clear());
        assertThrows(UnsupportedOperationException.class, () -> expected.findings().clear());
    }

    @Test
    void rejectsDuplicateAndDanglingIdentities() {
        var proof = proof(SNAPSHOT);
        var finding = finding(GAP_ID, ReviewFindingKind.MISSING_EVIDENCE, PROOF_ID);
        assertThrows(IllegalArgumentException.class, () -> report(SNAPSHOT, List.of(proof, proof), List.of()));
        assertThrows(IllegalArgumentException.class, () -> report(SNAPSHOT, List.of(proof), List.of(finding, finding)));
        assertThrows(IllegalArgumentException.class, () -> report(SNAPSHOT, List.of(), List.of(finding)));
        assertThrows(IllegalArgumentException.class, () -> new ReviewFinding(GAP_ID, finding.kind(),
                PROOF_ID, List.of(SUPPORTED_ID), "Primary must be retained"));
        assertThrows(IllegalArgumentException.class, () -> new ReviewFinding(GAP_ID, finding.kind(),
                PROOF_ID, List.of(PROOF_ID, PROOF_ID), "Duplicate evidence"));
    }

    @Test
    void distinguishesEmptyCompleteFromUnfinishedAndRetainsKnownFindings() {
        var empty = report(SNAPSHOT, List.of(), List.of());
        var partial = new ReviewReport(MISSING, Optional.empty(), EvaluationExecutionStatus.INCOMPLETE,
                false, List.of(), List.of(), COUNTS, "Not enough evidence");
        assertTrue(empty.exhaustive());
        assertFalse(partial.exhaustive());
        assertTrue(partial.upstreamCoverage().isEmpty());

        var limit = new ProcessingAccounting(1, 0, 1, Optional.of(ProcessingAccounting.Limit.FINDING_COUNT));
        var f = finding(GAP_ID, ReviewFindingKind.UNSUPPORTED_CAPABILITY, UNSUPPORTED_ID);
        var known = new ReviewReport(MISSING, Optional.empty(), EvaluationExecutionStatus.INCOMPLETE,
                false, List.of(unsupported(MISSING)), List.of(f), limit, "Limit reached");
        assertEquals(List.of(f), known.findings());
        assertEquals(Optional.of(ProcessingAccounting.Limit.FINDING_COUNT), known.accounting().exhaustedLimit());
        assertThrows(IllegalArgumentException.class, () -> new ReviewReport(MISSING, Optional.empty(),
                EvaluationExecutionStatus.COMPLETE, false, known.evidence(), known.findings(), limit, "Contradiction"));
        assertThrows(IllegalArgumentException.class, () -> new ReviewReport(MISSING, Optional.empty(),
                EvaluationExecutionStatus.FAILED, true, List.of(), List.of(), COUNTS, "Contradiction"));
    }

    @Test
    void accountingRejectsNegativeWorkAndTraversal() {
        assertThrows(IllegalArgumentException.class, () -> new ProcessingAccounting(-1, 0, 0, Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> new ProcessingAccounting(0, -1, 0, Optional.empty()));
        assertThrows(IllegalArgumentException.class, () -> new ProcessingAccounting(0, 0, -1, Optional.empty()));
    }
}
