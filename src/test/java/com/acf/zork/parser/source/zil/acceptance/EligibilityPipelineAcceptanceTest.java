package com.acf.zork.parser.source.zil.acceptance;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.verification.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.*;

import static com.acf.zork.parser.source.zil.acceptance.EligibilityAcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityPipelineAcceptanceTest {
    @TempDir Path root;

    @Test void multiDocumentPositiveEvidenceReachesProtectedConsumer() throws Exception {
        var input = pipeline(root, multi(), List.of(ROOT, DEP), List.of(UNUSED));
        var result = evaluate(input);
        assertEquals(EligibilityStatus.ELIGIBLE, result.eligibility(), result.toString());
        assertEquals(EvaluationExecutionStatus.COMPLETE, result.execution());
        assertEquals(new UpstreamCoverage(AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.COMPLETE),
                result.review().upstreamCoverage().orElseThrow());
        assertTrue(result.review().exhaustive());
        assertEquals(POLICY, result.policy().orElseThrow().identity());
        partition(result);
        var requirements = result.policy().orElseThrow().requirements();
        assertEquals(6L, requirements.stream().filter(r -> r.condition() instanceof RequirementCondition.Stage).count());
        assertEquals(9L, requirements.stream().filter(r -> r.condition() instanceof RequirementCondition.Capability).count());
        assertEquals(3L, requirements.stream().filter(r -> r.condition() instanceof RequirementCondition.Integrity).count());
        assertEquals(2L, requirements.stream().filter(r -> r.condition() instanceof RequirementCondition.Prerequisite).count());
        assertTrue(result.outcomes().stream().allMatch(o -> o.disposition() == RequirementDisposition.SATISFIED
                || o.disposition() == RequirementDisposition.NOT_APPLICABLE));
        assertTrue(result.accounting().pending().isEmpty());
        assertTrue(result.review().evidence().stream().anyMatch(a -> a.sourcePath().filter(DEP::equals).isPresent()));
        assertFalse(result.review().evidence().stream().anyMatch(a -> a.span().filter(s -> s.sourcePath().equals(UNUSED)).isPresent()));
        assertEquals(1L, input.semantic().orElseThrow() instanceof SemanticAnalysisResult.Success success
                ? success.model().references().stream().filter(r -> r.resolution() instanceof ResolvedReference).count() : 0L);
        links(result);
        permitted(input, result);
    }

    @Test void emptySourceHasPositivePopulationNotVacuousSuccess() throws Exception {
        var input = single(root, "");
        var result = evaluate(input);
        assertEquals(EligibilityStatus.ELIGIBLE, result.eligibility());
        assertEquals(20, result.outcomes().size());
        assertTrue(result.outcomes().stream().allMatch(o -> o.disposition() == RequirementDisposition.SATISFIED));
        assertTrue(result.review().findings().isEmpty());
        assertFalse(result.review().evidence().isEmpty());
        partition(result);
        permitted(input, result);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<OBJECT DEVICE (DESC \"unterminated", "<OBJECT DEVICE",
            "<INSERT-FILE \"absent\">", "<INSERT-FILE \"root\">", "<INSERT-FILE <COMPUTE>>"})
    void realInterruptedDependencyPipelineCannotReachConsumer(String text) throws Exception {
        var files = single(text);
        write(root, files);
        var failure = assertInstanceOf(IncludeResolutionResult.Failure.class, resolve(root, manifest(files, "3"), tool("4")));
        var recognition = new UnsupportedConstructRecognizer().recognize(failure);
        var assessment = new CompletenessAssessor().assess(failure, recognition);
        var input = interrupted(assessment, recognition, Optional.empty(), failure);
        var result = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(new UpstreamCoverage(AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED),
                result.review().upstreamCoverage().orElseThrow());
        assertFalse(result.review().exhaustive());
        assertTrue(kinds(result).contains(ReviewFindingKind.UPSTREAM_PREREQUISITE));
        assertTrue(result.review().evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Stage s
                && s.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticFinding d
                && failure.diagnostics().contains(d.diagnostic())));
        links(result);
        rejected(POLICY, input, result);
    }

    @Test void realSemanticFailureRetainsOriginalDiagnostics() throws Exception {
        var files = single(";%%X <OBJECT>");
        write(root, files);
        var graph = assertInstanceOf(IncludeResolutionResult.Success.class, resolve(root, manifest(files, "3"), tool("4")));
        var semantic = assertInstanceOf(SemanticAnalysisResult.Failure.class, new StaticSemanticAnalyzer().analyze(graph.source()));
        var recognition = new UnsupportedConstructRecognizer().recognize(semantic);
        var assessment = new CompletenessAssessor().assess(semantic, recognition);
        var input = interrupted(assessment, recognition, Optional.of(semantic), graph);
        var result = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(UpstreamCoverage.from(assessment), result.review().upstreamCoverage().orElseThrow());
        assertTrue(result.review().evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Stage s
                && s.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticFinding d
                && semantic.diagnostics().contains(d.diagnostic())));
        rejected(POLICY, input, result);
    }

    @Test void modifiedBytesFailBeforeAnyDownstreamProducer() throws Exception {
        var expected = manifest(single("<ROUTINE MEASURE ()>"), "3");
        write(root, single("<ROUTINE MODIFIED ()>"));
        var failure = assertInstanceOf(SourceVerificationResult.Failure.class, new SourceVerifier().verify(root, expected));
        var scope = new CoverageScope(expected, List.of(), Optional.empty(), List.of());
        var claim = EvidenceSnapshot.of(new com.acf.zork.parser.source.zil.ImportIdentity(request("3"), tool("4")),
                PROFILE, scope, PLACEHOLDER);
        var input = new ReviewAggregationInput(new EligibilityContext(claim, claim), Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(failure));
        var decision = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, decision.eligibility());
        assertTrue(decision.review().upstreamCoverage().isEmpty());
        assertTrue(decision.review().evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Stage s
                && s.observation() instanceof EvidenceAnchor.StageObservation.VerificationFailure f
                && failure.failures().contains(f.failure()) && s.span().isEmpty()));
        rejected(POLICY, input, decision);
    }
}
