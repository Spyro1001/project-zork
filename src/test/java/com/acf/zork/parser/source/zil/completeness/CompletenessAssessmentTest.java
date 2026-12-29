package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnosticCode;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.*;
import java.util.stream.Stream;
import static com.acf.zork.parser.source.zil.completeness.CoverageFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static org.junit.jupiter.api.Assertions.*;

class CompletenessAssessmentTest {
    static Stream<Arguments> statuses() {
        // Independently enumerated matrix, not derived from production code.
        return Stream.of(
                Arguments.of(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE, true),
                Arguments.of(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL, true),
                Arguments.of(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.UNDETERMINED, true),
                Arguments.of(AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.COMPLETE, false),
                Arguments.of(AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.PARTIAL, false),
                Arguments.of(AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED, true),
                Arguments.of(AssessmentExecutionStatus.FAILED, LanguageCoverageStatus.COMPLETE, false),
                Arguments.of(AssessmentExecutionStatus.FAILED, LanguageCoverageStatus.PARTIAL, false),
                Arguments.of(AssessmentExecutionStatus.FAILED, LanguageCoverageStatus.UNDETERMINED, true));
    }
    @ParameterizedTest @MethodSource("statuses")
    void statusMatrix(AssessmentExecutionStatus execution, LanguageCoverageStatus coverage, boolean valid) {
        var exhaustive = coverage != LanguageCoverageStatus.UNDETERMINED;
        var disposition = coverage == LanguageCoverageStatus.PARTIAL ? RECOGNIZED_UNSUPPORTED : SUPPORTED;
        var inventory = inventory(List.of(FORM), exhaustive);
        List<ObligationOutcome> outcomes = List.of(classified(FORM, disposition));
        if (valid) {
            var result = assessment(SCOPE, inventory, outcomes, execution, coverage);
            assertEquals(execution, result.executionStatus());
            assertEquals(coverage, result.coverageStatus());
        } else {
            assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, outcomes, execution, coverage));
        }
    }
    @Test void completeAndPartialRequireExpectedOutcomes() {
        var inventory = inventory(List.of(FORM), true);
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, List.of(classified(FORM, SUPPORTED)),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL));
        for (var disposition : List.of(RECOGNIZED_UNSUPPORTED, UNCLASSIFIED)) {
            assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, List.of(classified(FORM, disposition)),
                    AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE));
            assertEquals(LanguageCoverageStatus.PARTIAL, assessment(SCOPE, inventory, List.of(classified(FORM, disposition)),
                    AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL).coverageStatus());
        }
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, List.of(classified(FORM, SUPPORTED)),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.UNDETERMINED));
    }
    @Test void explicitEmptyAndExcludedObligationsCanBeComplete() {
        assertEquals(LanguageCoverageStatus.COMPLETE, assessment(SCOPE, inventory(List.of(), true), List.of(),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE).coverageStatus());
        assertEquals(LanguageCoverageStatus.COMPLETE, assessment(SCOPE, inventory(List.of(FORM, PROPERTY), true),
                List.of(classified(FORM, OUT_OF_SCOPE), classified(PROPERTY, SUPPRESSED)),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE).coverageStatus());
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory(List.of(), false), List.of(),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE));
    }
    @Test void retainedKnownGapDoesNotCertifyPartialInventory() {
        for (var status : AssessmentExecutionStatus.values()) {
            var result = assessment(SCOPE, inventory(List.of(FORM), false), List.of(classified(FORM, RECOGNIZED_UNSUPPORTED)),
                    status, LanguageCoverageStatus.UNDETERMINED);
            assertEquals(List.of(classified(FORM, RECOGNIZED_UNSUPPORTED)), result.outcomes());
        }
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory(List.of(FORM), false),
                List.of(classified(FORM, RECOGNIZED_UNSUPPORTED)), AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL));
    }
    @Test void unfinishedAssessmentPreservesFindingsAndUnaccountedObligations() {
        var inventory = inventory(List.of(FORM, PROPERTY), false);
        var known = classified(PROPERTY, RECOGNIZED_UNSUPPORTED);
        for (var execution : List.of(AssessmentExecutionStatus.FAILED, AssessmentExecutionStatus.INCOMPLETE)) {
            var result = assessment(SCOPE, inventory, List.of(known), execution, LanguageCoverageStatus.UNDETERMINED);
            assertEquals(List.of(known), result.outcomes());
            assertEquals(2, result.inventory().obligations().size());
        }
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, List.of(known),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.UNDETERMINED));
    }
    @Test void missingEvidenceOverridesKnownUnsupported() {
        var inventory = inventory(List.of(FORM, PROPERTY), true);
        List<ObligationOutcome> outcomes = List.of(classified(FORM, UNCLASSIFIED),
                new ObligationOutcome.EvidenceGap(PROPERTY, List.of(), "No reliable observation"));
        var result = assessment(SCOPE, inventory, outcomes, AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.UNDETERMINED);
        assertEquals(outcomes, result.outcomes());
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, outcomes,
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.PARTIAL));
    }
    @Test void missingPopulationCannotBeCertifiedEvenWithCategoryEvidence() {
        var scope = new CoverageScope(MANIFEST, List.of(ROOT), Optional.empty(), List.of(MISSING));
        var inventory = inventory(List.of(FORM), true);
        assertThrows(IllegalArgumentException.class, () -> assessment(scope, inventory,
                List.of(classified(FORM, SUPPORTED)), AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE));
        assertEquals(LanguageCoverageStatus.UNDETERMINED, assessment(scope, inventory,
                List.of(classified(FORM, SUPPORTED)), AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED).coverageStatus());
    }
    @Test void rejectsDuplicateAndOrphanOutcomes() {
        var inventory = inventory(List.of(FORM), false);
        for (var outcomes : List.of(List.<ObligationOutcome>of(classified(FORM, SUPPORTED), classified(FORM, UNCLASSIFIED)),
                List.<ObligationOutcome>of(classified(PROPERTY, SUPPORTED)))) {
            assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory, outcomes,
                    AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED));
        }
    }
    @Test void rejectsForeignOrUnreferencedLocations() {
        for (var path : List.of(MISSING, OTHER)) {
            var id = id(CoverageObligationKind.ACTIVE_TOP_LEVEL_FORM, path, 0, "form");
            assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory(List.of(id), false),
                    List.of(classified(id, SUPPORTED)), AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED));
        }
    }
    @Test void rejectsMismatchedImportAndManifestEvidence() {
        for (var badEvidence : List.of(
                new CoverageEvidence(identity("3"), MANIFEST, AnalysisStage.STATIC_SEMANTIC, FORM.location(),
                        "rule", "context", "observation", Optional.empty(), Optional.empty(), List.of()),
                new CoverageEvidence(IDENTITY, new SourceManifest(1, REQUEST, List.of(file(ROOT))), AnalysisStage.STATIC_SEMANTIC,
                        FORM.location(), "rule", "context", "observation", Optional.empty(), Optional.empty(), List.of()))) {
            var outcome = new ObligationOutcome.Classified(FORM, SUPPORTED, List.of(badEvidence), "rationale", Optional.empty());
            assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory(List.of(FORM), false), List.of(outcome),
                    AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED));
        }
    }
    @Test void warningRemainsIndependentOfCoverageAndDiagnosticsArePreserved() {
        var warning = new SemanticDiagnostic(SemanticDiagnosticCode.UNRESOLVED_REFERENCE, "Synthetic unresolved reference", span(DEP, 2, 4));
        var ev = new CoverageEvidence(IDENTITY, MANIFEST, AnalysisStage.STATIC_SEMANTIC, REF.location(), "rule", "context",
                "Recognized reference role", Optional.empty(), Optional.empty(), List.of(warning));
        var outcome = new ObligationOutcome.Classified(REF, SUPPORTED, List.of(ev), "Role supported despite target defect", Optional.empty());
        var result = new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IDENTITY, SCOPE, inventory(List.of(REF), true),
                List.of(outcome), List.of(warning), AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE, "normal");
        assertSame(warning, result.upstreamDiagnostics().getFirst());
        assertSame(warning, result.outcomes().getFirst().evidence().getFirst().diagnostics().getFirst());
        assertEquals(LanguageCoverageStatus.COMPLETE, result.coverageStatus());
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE, inventory(List.of(REF), true), List.of(outcome),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE));
    }
    @Test void upstreamFatalErrorBlocksCertificationWithoutReclassifying() {
        var error = new SemanticDiagnostic(SemanticDiagnosticCode.INVALID_DECLARATION, "Synthetic fatal error", span(ROOT, 0, 2));
        var inventory = inventory(List.of(FORM), true);
        var known = classified(FORM, SUPPORTED);
        assertThrows(IllegalArgumentException.class, () -> new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IDENTITY, SCOPE,
                inventory, List.of(known), List.of(error), AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE, "normal"));
        var result = new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IDENTITY, SCOPE, inventory,
                List.of(known), List.of(error), AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED, "upstream fatal");
        assertSame(error, result.upstreamDiagnostics().getFirst());
        assertEquals(List.of(known), result.outcomes());
    }
    @Test void rejectsUnknownProfileInsteadOfReinterpretingIt() {
        assertThrows(IllegalArgumentException.class, () -> new CompletenessAssessment(
                new CoverageProfileIdentity(CoverageProfileIdentity.PROFILE_NAME, "2.0.0"),
                IDENTITY, SCOPE, inventory(List.of(), true), List.of(), List.of(),
                AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE, "normal"));
    }
    @Test void rejectsForeignCategoryEvidence() {
        var proof = new ObligationInventory.CategoryEvidence(CoverageObligationKind.ACTIVE_TOP_LEVEL_FORM, 1,
                new CoverageEvidence(identity("3"), MANIFEST, AnalysisStage.COMPLETENESS,
                        prerequisite(AnalysisStage.COMPLETENESS), "rule", "context", "observation",
                        Optional.empty(), Optional.empty(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> assessment(SCOPE,
                new ObligationInventory(List.of(FORM), List.of(proof)), List.of(classified(FORM, SUPPORTED)),
                AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED));
    }
    @Test void rejectsManifestFromDifferentSourceRequest() {
        var changed = new com.acf.zork.parser.source.zil.ZilParseRequest(REQUEST.sourceRevision(), 2, REQUEST.serial(),
                REQUEST.entryPath(), REQUEST.encoding(), REQUEST.buildOptions());
        var different = new SourceManifest(1, changed, MANIFEST.files());
        var scope = new CoverageScope(different, List.of(ROOT, DEP), Optional.of(List.of(OTHER)), List.of());
        assertThrows(IllegalArgumentException.class, () -> assessment(scope, inventory(List.of(), false), List.of(),
                AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED));
        assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, different,
                AnalysisStage.STATIC_SEMANTIC, FORM.location(), "rule", "context", "observation",
                Optional.empty(), Optional.empty(), List.of()));
    }
    @Test void retainsUnlocatedRequiredDocumentEvidenceGap() {
        var missing = new CoverageLocation.PrerequisiteLocation(AnalysisStage.DEPENDENCY, Optional.of(MISSING));
        var obligation = new CoverageObligationId(CoverageObligationKind.PREREQUISITE_EVIDENCE, missing, "source-unavailable");
        var scope = new CoverageScope(MANIFEST, List.of(ROOT), Optional.empty(), List.of(MISSING));
        var gap = new ObligationOutcome.EvidenceGap(obligation, List.of(), "Required source was unavailable");
        var result = assessment(scope, inventory(List.of(obligation), false), List.of(gap),
                AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED);
        assertEquals(List.of(gap), result.outcomes());
        assertEquals(Optional.of(MISSING), gap.id().location().sourcePath());
        assertFalse(missing.spanUnavailableReason().isBlank());
    }
    @Test void arbitraryMutableDiagnosticImplementationsAreNotAdmitted() {
        SourceDiagnostic unknown = new SourceDiagnostic() {
            @Override public com.acf.zork.parser.source.location.SourceSpan span() { return CoverageFixtures.span(ROOT, 0, 2); }
            @Override public DiagnosticSeverity severity() { return DiagnosticSeverity.WARNING; }
            @Override public String message() { return "Untrusted implementation"; }
        };
        assertThrows(IllegalArgumentException.class, () -> new CompletenessAssessment(CoverageProfileIdentity.INITIAL,
                IDENTITY, SCOPE, inventory(List.of(), false), List.of(), List.of(unknown),
                AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED, "test"));
        assertThrows(IllegalArgumentException.class, () -> new CoverageEvidence(IDENTITY, MANIFEST,
                AnalysisStage.STATIC_SEMANTIC, FORM.location(), "rule", "context", "observation",
                Optional.empty(), Optional.empty(), List.of(unknown)));
    }
}
