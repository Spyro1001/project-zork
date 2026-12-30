package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.completeness.RecognitionFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class RecognitionBoundaryTest {
    @TempDir Path root;
    private final UnsupportedConstructRecognizer recognizer = new UnsupportedConstructRecognizer();

    @Test void repeatedEdgesDoNotRepeatDocumentOccurrences() throws Exception {
        var input = assertInstanceOf(SemanticAnalysisResult.Success.class, analyze(root, Map.of(
                "src/root.zil", "<INSERT-FILE \"dependency\"> <INSERT-FILE \"dependency\"> <MYSTERY>",
                "src/dependency.zil", "<MYSTERY> <MYSTERY>",
                "unused.zil", "<MYSTERY>")));
        var result = recognizer.recognize(input);
        assertTrue(result.completed());
        assertEquals(List.of(CoverageFixtures.ROOT, CoverageFixtures.DEP), result.scope().reachableDocuments());
        assertEquals(List.of(CoverageFixtures.OTHER), result.scope().unreferencedDocuments().orElseThrow());
        assertEquals(2, classified(result, SOURCE_DEPENDENCY, "directive").size());
        var unknown = gaps(result);
        assertEquals(3, unknown.size());
        assertEquals(List.of(CoverageFixtures.ROOT, CoverageFixtures.DEP, CoverageFixtures.DEP),
                unknown.stream().map(o -> provenance(o).span().sourcePath()).toList());
        assertEquals(3, unknown.stream().map(ObligationOutcome.Classified::id).distinct().count());
        assertSame(input.identity(), result.identity());
        assertSame(input.manifest(), result.scope().manifest());
    }

    @ParameterizedTest @ValueSource(strings = {";<INSERT-FILE \"absent\">", "'<INSERT-FILE \"absent\">",
            "<QUOTE <INSERT-FILE \"absent\">>"})
    void inertIncludeDoesNotCreateDependencyOrGap(String text) throws Exception {
        var result = recognize(root, text);
        assertTrue(result.completed());
        assertTrue(gaps(result).isEmpty());
        var outcome = classified(result, SOURCE_DEPENDENCY, "directive").getFirst();
        assertTrue(outcome.exclusion().isPresent());
        assertEquals(1, result.scope().reachableDocuments().size());
    }

    @Test void missingDependencyDoesNotInventGraphOrOccurrenceIndex() throws Exception {
        var input = assertInstanceOf(IncludeResolutionResult.Failure.class, resolve(root,
                Map.of("src/root.zil", "<INSERT-FILE \"absent\">")));
        var result = recognizer.recognize(input);
        assertFalse(result.completed());
        assertEquals(RecognitionStatus.MISSING_EVIDENCE, result.status());
        assertFalse(result.scope().established());
        assertTrue(result.scope().reachableDocuments().isEmpty());
        assertEquals("src/absent.zil", result.scope().unavailableRequiredDocuments().getFirst().value());
        assertEquals(input.diagnostics(), result.upstreamDiagnostics());
        assertTrue(result.outcomes().stream().allMatch(o -> o instanceof ObligationOutcome.EvidenceGap
                && o.id().location() instanceof CoverageLocation.PrerequisiteLocation));
    }

    @ParameterizedTest @ValueSource(strings = {"<OBJECT>", "<OBJECT SENSOR (DESC 42)>", "<OBJECT SENSOR (ACTION)>",
            "<GLOBAL BAD>", "<OBJECT SENSOR <BOGUS>>"})
    void semanticFailureRetainsReaderEvidenceWithoutInventingSemanticEvidence(String text) throws Exception {
        var input = assertInstanceOf(SemanticAnalysisResult.Failure.class, analyze(root,
                ";%%X " + text));
        var result = recognizer.recognize(input);
        assertFalse(result.completed());
        assertEquals(input.diagnostics(), result.upstreamDiagnostics());
        assertEquals(1, classified(result, READER_CONSTRUCT, "reader-evaluation").size());
        assertTrue(classified(result, DECLARATION_KIND_AND_CONTEXT, "header").isEmpty());
        assertTrue(classified(result, ACTIVE_TOP_LEVEL_FORM, "form-role").isEmpty());
        assertTrue(result.outcomes().stream().anyMatch(o -> o instanceof ObligationOutcome.EvidenceGap
                && o.id().kind() == PREREQUISITE_EVIDENCE));
    }

    @Test void noSemanticStageIsNotEquivalentToNoUnsupportedConstructs() throws Exception {
        var input = assertInstanceOf(IncludeResolutionResult.Success.class,
                resolve(root, Map.of("src/root.zil", "<OBJECT SENSOR>")));
        var result = recognizer.recognize(input);
        assertFalse(result.completed());
        assertTrue(gaps(result).isEmpty());
        assertTrue(result.outcomes().stream().anyMatch(ObligationOutcome.EvidenceGap.class::isInstance));
    }

    @Test void partialTraversalRetainsPriorIndependentFinding() throws Exception {
        var input = success(root, "<MYSTERY> <MYSTERY>");
        var result = recognizer.recognize(input, new RecognitionLimits(1000, 1, 1000));
        assertFalse(result.completed());
        assertEquals(1, gaps(result).size());
        assertEquals(0, provenance(gaps(result).getFirst()).span().start().offset());
        assertEquals(RecognitionStatus.OUTCOME_LIMIT_EXCEEDED, result.status());
        assertTrue(result.rationale().contains("occurrence budget"));
        var full = recognizer.recognize(input, new RecognitionLimits(1000, 2, 1000));
        assertTrue(full.completed());
        assertEquals(2, gaps(full).size());
    }

    @Test void exactTraversalBoundaryAndZeroOutcomeLimitOnEmptyInput() throws Exception {
        var empty = success(root.resolve("empty"), "");
        assertTrue(recognizer.recognize(empty, new RecognitionLimits(1, 0, 0)).completed());
        assertFalse(recognizer.recognize(empty, new RecognitionLimits(0, 0, 0)).completed());
        var text = "<MYSTERY>";
        var input = success(root.resolve("unknown"), text);
        assertTrue(recognizer.recognize(input, new RecognitionLimits(text.length() + 1L, 1, 0)).completed());
        assertEquals(RecognitionStatus.TRAVERSAL_LIMIT_EXCEEDED,
                recognizer.recognize(input, new RecognitionLimits(text.length(), 1, 0)).status());
    }

    @Test void diagnosticLinkBudgetAndIndependentUpstreamDiagnostics() throws Exception {
        var input = success(root, "<OBJECT SENSOR (CALIBRATION 1)>");
        var result = recognizer.recognize(input, new RecognitionLimits(10000, 10000, 0));
        assertFalse(result.completed());
        assertEquals(RecognitionStatus.DIAGNOSTIC_LINK_LIMIT_EXCEEDED, result.status());
        assertTrue(result.rationale().contains("diagnostic-link budget"));
        assertEquals(input.diagnostics(), result.upstreamDiagnostics());
    }

    @Test void unestablishedPropertyAnnotationsAreEvidenceGapsNotSupport() throws Exception {
        var input = success(root, "<OBJECT SENSOR (DESC \"Instrument\")>");
        var model = input.model();
        var d = model.declarations().getFirst();
        var p = d.properties().getFirst();
        var unclassified = new PropertyOccurrence(p.nameNode(), p.expressions(), p.provenance(), p.sourceNode());
        var changed = new Declaration(d.candidate(), d.symbols(), List.of(unclassified));
        var partial = new SemanticModel(model.source(), List.of(changed), List.of(), model.symbolIndex(), List.of(), List.of());
        var result = recognizer.recognize(new SemanticAnalysisResult.Success(partial));
        assertFalse(result.completed());
        assertTrue(result.outcomes().stream().anyMatch(o -> o instanceof ObligationOutcome.EvidenceGap
                && o.id().kind() == DECLARATION_PROPERTY));
    }

    @Test void noMutationAndNoHostPathsInExecutionEvidence() throws Exception {
        var input = success(root, "<OBJECT SENSOR (CALIBRATION 3)> ;%X");
        var expected = input.model();
        var diagnostics = List.copyOf(input.diagnostics());
        var result = recognizer.recognize(input);
        assertSame(expected, input.model());
        assertEquals(diagnostics, input.diagnostics());
        assertEquals(1, input.model().declarations().getFirst().properties().size());
        assertThrows(UnsupportedOperationException.class, () -> result.outcomes().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.upstreamDiagnostics().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.outcomes().getFirst().evidence().clear());
        assertFalse(result.rationale().contains(root.toString()));
        assertTrue(result.outcomes().stream().noneMatch(o -> o.rationale().contains(root.toString())));
    }

    @Test void wideIndependentOccurrencePopulationIsConservedAndBounded() throws Exception {
        var input = success(root, "<MYSTERY> ".repeat(1024));
        var full = recognizer.recognize(input);
        assertTrue(full.completed());
        assertEquals(1024, gaps(full).size());
        var bounded = recognizer.recognize(input, new RecognitionLimits(100000, 512, 0));
        assertEquals(RecognitionStatus.OUTCOME_LIMIT_EXCEEDED, bounded.status());
        assertEquals(full.outcomes().subList(0, 512), bounded.outcomes());
    }

    @Test void resultRejectsDuplicateAndOutOfPopulationEvidence() throws Exception {
        var result = recognize(root, "<MYSTERY>");
        var occurrence = result.outcomes().getFirst();
        assertThrows(IllegalArgumentException.class, () -> new RecognitionResult(result.profile(), result.identity(),
                result.scope(), List.of(occurrence, occurrence), result.upstreamDiagnostics(), result.status(), result.rationale()));
        var unrelated = CoverageFixtures.classified(CoverageFixtures.REF, SUPPORTED);
        assertThrows(IllegalArgumentException.class, () -> new RecognitionResult(result.profile(), result.identity(),
                result.scope(), List.of(unrelated), result.upstreamDiagnostics(), result.status(), result.rationale()));
    }

    @Test void invalidLimitsRejectNegativeAllowances() {
        assertThrows(IllegalArgumentException.class, () -> new RecognitionLimits(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new RecognitionLimits(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new RecognitionLimits(0, 0, -1));
    }
}
