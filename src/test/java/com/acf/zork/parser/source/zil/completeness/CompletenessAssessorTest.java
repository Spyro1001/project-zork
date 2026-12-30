package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.semantic.SemanticAnalysisResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.RecognitionFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class CompletenessAssessorTest {
    @TempDir Path root;
    private final CompletenessAssessor assessor = new CompletenessAssessor();
    private final UnsupportedConstructRecognizer recognizer = new UnsupportedConstructRecognizer();

    private CompletenessAssessment assess(String text) throws Exception {
        var input = success(root, text);
        return assessor.assess(input, recognizer.recognize(input));
    }

    private static void complete(CompletenessAssessment report, LanguageCoverageStatus coverage) {
        assertEquals(AssessmentExecutionStatus.COMPLETE, report.executionStatus(), report.executionRationale());
        assertEquals(coverage, report.coverageStatus());
        assertEquals(9, report.inventory().exhaustiveCategories().size());
        assertEquals(report.inventory().obligations().size(), report.outcomes().size());
    }

    @Test void verifiedEmptyPopulationHasSevenPositivePrerequisitesAndEightEmptyCategories() throws Exception {
        var report = assess("");
        complete(report, LanguageCoverageStatus.COMPLETE);
        assertEquals(new CompletenessSummary(7, 7, 0, 0, 0, 0, 0, 0), CompletenessSummary.from(report));
        assertEquals(8, report.inventory().exhaustiveCategories().stream().filter(p -> p.accountedCount() == 0).count());
    }

    @Test void supportedObjectRetainsSixIndependentOccurrenceObligations() throws Exception {
        var report = assess("<OBJECT SENSOR (DESC \"Instrument\")>");
        complete(report, LanguageCoverageStatus.COMPLETE);
        assertEquals(new CompletenessSummary(13, 13, 0, 0, 0, 0, 0, 0), CompletenessSummary.from(report));
        assertEquals(1, count(report, ACTIVE_TOP_LEVEL_FORM));
        assertEquals(2, count(report, DECLARATION_KIND_AND_CONTEXT));
        assertEquals(1, count(report, DECLARATION_PROPERTY));
        assertEquals(2, count(report, PROPERTY_VALUE_EXPRESSION));
    }

    @Test void knownUnsupportedAndUnclassifiedAreIndependentOfExecution() throws Exception {
        var report = assess("<OBJECT SENSOR (CALIBRATION 42)> <MYSTERY>");
        complete(report, LanguageCoverageStatus.PARTIAL);
        assertEquals(new CompletenessSummary(14, 11, 1, 2, 0, 0, 0, 0), CompletenessSummary.from(report));
    }

    @ParameterizedTest @ValueSource(strings = {";<OBJECT SENSOR>", "'<OBJECT SENSOR>", "<QUOTE <OBJECT SENSOR>>",
            "<ROUTINE CHECK () <WORK .VALUE ,VALUE>>", "<GLOBAL VALUE 42>", "<OBJECT SENSOR (DESC \"test\")>"})
    void explicitExclusionsDoNotBecomeCoverageGaps(String text) throws Exception {
        complete(assess(text), LanguageCoverageStatus.COMPLETE);
    }

    @ParameterizedTest @ValueSource(strings = {";%%X", "'%X", "<QUOTE %X>", "<MYSTERY>", "42",
            "<ROUTINE CHECK () <OBJECT SENSOR>>", "<OBJECT SENSOR (CALIBRATION 42)>"})
    void independentInventoryConservesReviewObligations(String text) throws Exception {
        complete(assess(text), LanguageCoverageStatus.PARTIAL);
    }

    @Test void recognizedPrefixRetainedOnInterruptedRecognition() throws Exception {
        var input = success(root, "<MYSTERY> <MYSTERY>");
        var recognition = recognizer.recognize(input, new RecognitionLimits(1000, 1, 1000));
        var report = assessor.assess(input, recognition);
        assertEquals(AssessmentExecutionStatus.INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertTrue(report.outcomes().contains(recognition.outcomes().getFirst()));
        assertEquals(1, CompletenessSummary.from(report).unclassified());
        assertTrue(CompletenessSummary.from(report).evidenceGaps() >= 2);
        assertFalse(report.inventory().hasExhaustivenessEvidence());
    }

    @Test void normallyCompletedButOmittedRecognitionOutcomeIsExplicitGap() throws Exception {
        var input = success(root, "<MYSTERY> <MYSTERY>");
        var original = recognizer.recognize(input);
        var shortened = replacement(original, original.outcomes().subList(0, 1));
        var report = assessor.assess(input, shortened);
        assertEquals(AssessmentExecutionStatus.COMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        var missing = report.outcomes().stream().filter(o -> o.id().equals(original.outcomes().getLast().id())).findFirst().orElseThrow();
        assertInstanceOf(ObligationOutcome.EvidenceGap.class, missing);
        assertTrue(report.outcomes().contains(original.outcomes().getFirst()));
        assertFalse(report.inventory().hasExhaustivenessEvidence());
    }

    @Test void unexpectedOutcomeIsNotCertified() throws Exception {
        var input = success(root, "<MYSTERY>");
        var original = recognizer.recognize(input);
        var existing = assertInstanceOf(ObligationOutcome.Classified.class, original.outcomes().getFirst());
        var unexpectedId = new CoverageObligationId(ACTIVE_TOP_LEVEL_FORM, existing.id().location(), "extra-role");
        var extra = new ObligationOutcome.Classified(unexpectedId, ConstructDisposition.SUPPORTED, existing.evidence(),
                "Synthetic extra outcome", Optional.empty());
        var report = assessor.assess(input, replacement(original, List.of(existing, extra)));
        assertEquals(AssessmentExecutionStatus.COMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertInstanceOf(ObligationOutcome.EvidenceGap.class, report.outcomes().stream()
                .filter(o -> o.id().equals(unexpectedId)).findFirst().orElseThrow());
        assertTrue(report.outcomes().contains(existing));
    }

    @Test void differentInputEvidenceIsNotMixed() throws Exception {
        var original = success(root.resolve("a"), "<MYSTERY>");
        var another = success(root.resolve("b"), "<OBJECT SENSOR>");
        var report = assessor.assess(another, recognizer.recognize(original));
        assertEquals(AssessmentExecutionStatus.INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertEquals(another.manifest(), report.scope().manifest());
        assertEquals(0, CompletenessSummary.from(report).unclassified());
        assertTrue(report.outcomes().stream().anyMatch(o -> o.id().role().equals("recognition-evidence")
                && o instanceof ObligationOutcome.EvidenceGap));
    }

    @Test void acceptedIncludeWithoutSemanticStageIsIncomplete() throws Exception {
        var input = assertInstanceOf(IncludeResolutionResult.Success.class, resolve(root, Map.of("src/root.zil", "<OBJECT SENSOR>")));
        var report = assessor.assess(input, recognizer.recognize(input));
        assertEquals(AssessmentExecutionStatus.INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertTrue(report.scope().established());
    }

    @Test void missingIncludePreservesOriginalDiagnosticAndPrerequisiteWithoutFabricatedSpan() throws Exception {
        var input = assertInstanceOf(IncludeResolutionResult.Failure.class,
                resolve(root, Map.of("src/root.zil", "<INSERT-FILE \"absent\">")));
        var report = assessor.assess(input, recognizer.recognize(input));
        assertEquals(AssessmentExecutionStatus.INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertFalse(report.scope().established());
        assertEquals(input.diagnostics(), report.upstreamDiagnostics());
        assertTrue(report.outcomes().stream().allMatch(o -> o.id().location() instanceof CoverageLocation.PrerequisiteLocation));
        assertTrue(report.outcomes().stream().anyMatch(o -> o.id().role().equals("required-document")));
    }

    @Test void semanticFailurePreservesKnownReaderGap() throws Exception {
        var input = assertInstanceOf(SemanticAnalysisResult.Failure.class, analyze(root, ";%%X <OBJECT>"));
        var report = assessor.assess(input, recognizer.recognize(input));
        assertEquals(AssessmentExecutionStatus.INCOMPLETE, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertEquals(1, CompletenessSummary.from(report).recognizedUnsupported());
        assertEquals(input.diagnostics(), report.upstreamDiagnostics());
    }

    @Test void resolvedReferencesAndIntegrityWarningsAreNotCoverageGaps() throws Exception {
        var report = assess("<OBJECT SENSOR (IN MISSING)>");
        complete(report, LanguageCoverageStatus.COMPLETE);
        assertEquals(1, count(report, SYMBOLIC_REFERENCE));
        assertFalse(report.upstreamDiagnostics().isEmpty());
    }

    @Test void repeatedEdgesAndUnreferencedDocumentsConserveOccurrencePopulation() throws Exception {
        var input = assertInstanceOf(SemanticAnalysisResult.Success.class, analyze(root, Map.of(
                "src/root.zil", "<INSERT-FILE \"dependency\"> <INSERT-FILE \"dependency\">",
                "src/dependency.zil", "<MYSTERY> <MYSTERY>",
                "unused.zil", "<MYSTERY>")));
        var report = assessor.assess(input, recognizer.recognize(input));
        complete(report, LanguageCoverageStatus.PARTIAL);
        assertEquals(2, count(report, SOURCE_DEPENDENCY));
        assertEquals(4, count(report, ACTIVE_TOP_LEVEL_FORM));
        assertEquals(2, CompletenessSummary.from(report).unclassified());
        assertEquals(List.of(CoverageFixtures.OTHER), report.scope().unreferencedDocuments().orElseThrow());
    }

    @Test void obligationBoundaryRetainsPriorFindingsWithoutFalseCompleteness() throws Exception {
        var input = success(root, "<MYSTERY>");
        var recognition = recognizer.recognize(input);
        for (int n = 0; n <= 8; n++) {
            var report = assessor.assess(input, recognition, new CompletenessLimits(1000, n, 1000));
            assertEquals(n, report.inventory().obligations().size());
            assertEquals(n == 8 ? LanguageCoverageStatus.PARTIAL : LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
            if (n > 0) assertTrue(report.outcomes().contains(recognition.outcomes().getFirst()));
        }
    }

    @Test void workBoundaryIsDeterministicAndLeavesNoContamination() throws Exception {
        var input = success(root, "<MYSTERY>");
        var recognition = recognizer.recognize(input);
        var expected = assessor.assess(input, recognition);
        int boundary = -1;
        for (int i = 0; i < 100; i++) {
            var limits = new CompletenessLimits(i, 100, 1000);
            var report = assessor.assess(input, recognition, limits);
            assertEquals(report, assessor.assess(input, recognition, limits));
            assertTrue(report.outcomes().contains(recognition.outcomes().getFirst()));
            if (report.executionStatus() == AssessmentExecutionStatus.COMPLETE) {
                assertEquals(expected, report);
                boundary = i;
                break;
            }
            assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        }
        assertTrue(boundary > 0);
        assertEquals(expected, assessor.assess(input, recognition));
    }

    @Test void concurrentInvocationsReportSameImmutableEvidence() throws Exception {
        var input = success(root, "<OBJECT SENSOR (CALIBRATION 42)> ;%%X");
        var recognition = recognizer.recognize(input);
        var expected = assessor.assess(input, recognition);
        try (var executor = Executors.newFixedThreadPool(4)) {
            List<Callable<CompletenessAssessment>> jobs = Collections.nCopies(16, () -> assessor.assess(input, recognition));
            for (var future : executor.invokeAll(jobs)) assertEquals(expected, future.get());
        }
        assertThrows(UnsupportedOperationException.class, () -> expected.outcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> expected.inventory().obligations().clear());
    }

    @Test void contradictoryRuleEvidenceIsReportedWithoutCertification() throws Exception {
        var input = success(root, "<MYSTERY>");
        var original = recognizer.recognize(input);
        var existing = assertInstanceOf(ObligationOutcome.Classified.class, original.outcomes().getFirst());
        var evidence = existing.evidence().getFirst();
        var contradictory = new CoverageEvidence(evidence.identity(), evidence.manifest(), evidence.stage(),
                evidence.location(), "wrong.rule", evidence.context(), evidence.observation(), evidence.declaration(),
                evidence.semanticEvidence(), evidence.diagnostics());
        var changed = new ObligationOutcome.Classified(existing.id(), existing.disposition(),
                List.of(contradictory), existing.rationale(), existing.exclusion());
        var report = assessor.assess(input, replacement(original, List.of(changed)));
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        var gap = assertInstanceOf(ObligationOutcome.EvidenceGap.class, report.outcomes().stream()
                .filter(o -> o.id().equals(existing.id())).findFirst().orElseThrow());
        assertEquals(List.of(contradictory), gap.evidence());
    }

    @Test void fatalIndependentInventoryConflictRetainsEarlierKnownFinding() throws Exception {
        var input = success(root, "<MYSTERY> <OBJECT SENSOR (IN MISSING)>");
        var recognition = recognizer.recognize(input);
        var model = input.model();
        var reference = model.references().getFirst();
        var inconsistent = new com.acf.zork.parser.source.zil.semantic.SemanticModel(model.source(), model.declarations(),
                model.unacceptedCandidates(), model.symbolIndex(), List.of(reference, reference), model.semanticDiagnostics());
        var report = assessor.assess(new SemanticAnalysisResult.Success(inconsistent), recognition);
        assertEquals(AssessmentExecutionStatus.FAILED, report.executionStatus());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, report.coverageStatus());
        assertEquals(1, CompletenessSummary.from(report).unclassified());
        assertFalse(report.inventory().hasExhaustivenessEvidence());
        complete(assessor.assess(input, recognition), LanguageCoverageStatus.PARTIAL);
    }

    @ParameterizedTest @ValueSource(strings = {"<PROPDEF SAMPLE 0> <OBJECT SENSOR (SAMPLE '<COMPUTE !,X>)>",
            "'#TYPE 7", "<;X QUOTE ;Y <OBJECT SENSOR> ;Z>",
            "<DIRECTIONS NORTH SOUTH>", ";<INSERT-FILE \"absent\">"})
    void independentlyScheduledReaderAndDeclarationSlotsReconcile(String text) throws Exception {
        complete(assess(text), LanguageCoverageStatus.COMPLETE);
    }

    @ParameterizedTest @ValueSource(strings = {"<PROPDEF SAMPLE 0> <OBJECT SENSOR (SAMPLE (A '<COMPUTE !,X>))>",
            "<OBJECT SENSOR (ACTION <OBJECT NESTED>)>", "<OBJECT SENSOR!-NAMESPACE>",
            "<QUOTE <OBJECT SENSOR> EXTRA>", "#TYPE <OBJECT SENSOR>", "%<OUTER ;<OBJECT SENSOR>>"})
    void independentlyScheduledUnsupportedContextsReconcile(String text) throws Exception {
        complete(assess(text), LanguageCoverageStatus.PARTIAL);
    }

    private static long count(CompletenessAssessment report, CoverageObligationKind kind) {
        return report.inventory().obligations().stream().filter(id -> id.kind() == kind).count();
    }

    private static RecognitionResult replacement(RecognitionResult r, List<ObligationOutcome> outcomes) {
        return new RecognitionResult(r.profile(), r.identity(), r.scope(), outcomes, r.upstreamDiagnostics(), r.status(), r.rationale());
    }
}
