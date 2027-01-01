package com.acf.zork.parser.source.zil.acceptance;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;

import static com.acf.zork.parser.source.zil.acceptance.EligibilityAcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityEvidenceAcceptanceTest {
    @TempDir Path root;

    @Test void completeCoverageDoesNotEraseDistinctIntegrityDefects() throws Exception {
        var input = single(root, "<ROUTINE MEASURE ()> <ROUTINE MEASURE ()> "
                + "<OBJECT SENSOR (ACTION MEASURE)> <OBJECT TOOL (ACTION ABSENT)>");
        var result = evaluate(input);
        assertEquals(LanguageCoverageStatus.COMPLETE, result.review().upstreamCoverage().orElseThrow().coverage());
        assertEquals(EvaluationExecutionStatus.COMPLETE, result.execution());
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertTrue(kinds(result).containsAll(Set.of(ReviewFindingKind.DUPLICATE_DECLARATION,
                ReviewFindingKind.AMBIGUOUS_REFERENCE, ReviewFindingKind.UNRESOLVED_REFERENCE)));
        assertEquals(RequirementDisposition.UNSATISFIED, outcome(result, "REQ-INT-02").disposition());
        assertEquals(RequirementDisposition.UNSATISFIED, outcome(result, "REQ-INT-03").disposition());
        assertEquals(RequirementDisposition.SATISFIED, outcome(result, "REQ-PRE-02").disposition());
        var integrity = result.review().evidence().stream().filter(EvidenceAnchor.Integrity.class::isInstance)
                .map(EvidenceAnchor.Integrity.class::cast).toList();
        for (var anchor : integrity) {
            assertEquals(Optional.of(anchor.diagnostic().span()), anchor.span());
            assertTrue(input.assessment().orElseThrow().upstreamDiagnostics().contains(anchor.diagnostic()));
        }
        assertFalse(integrity.isEmpty());
        partition(result);
        links(result);
        rejected(POLICY, input, result);
    }

    @Test void mixedConstructsPreserveUnknownRolesReaderPrecedenceAndIntegrity() throws Exception {
        var input = single(root, "<DEFMAC SYNTH () <WORK>> <COND (<TEST> <WORK>)> "
                + "'<OUTER %%X> ;<OBJECT INERT> <OBJECT DEVICE (ACTION <COMPUTE>)> "
                + "<OBJECT TOOL (ACTION ABSENT)>");
        var result = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(LanguageCoverageStatus.PARTIAL, result.review().upstreamCoverage().orElseThrow().coverage());
        assertTrue(kinds(result).containsAll(Set.of(ReviewFindingKind.UNCLASSIFIED_CONSTRUCT,
                ReviewFindingKind.READER_EVALUATION, ReviewFindingKind.COMPUTED_EXPRESSION,
                ReviewFindingKind.JUSTIFIED_EXCLUSION, ReviewFindingKind.UNRESOLVED_REFERENCE)));
        assertFalse(kinds(result).contains(ReviewFindingKind.MACRO_REVIEW));
        assertFalse(kinds(result).contains(ReviewFindingKind.CONDITIONAL_COMPILATION));
        assertEquals(RequirementDisposition.UNSATISFIED, outcome(result, "REQ-INT-03").disposition());
        for (var original : input.assessment().orElseThrow().outcomes()) {
            assertTrue(result.review().evidence().stream().anyMatch(a -> a instanceof EvidenceAnchor.Construct c
                    && c.obligation().equals(original.id()) && c.outcome().filter(original::equals).isPresent()));
        }
        links(result);
        rejected(POLICY, input, result);
    }

    @Test void uniformExclusionDoesNotExcludeAnAdjacentActiveConstruct() throws Exception {
        var safe = single(root.resolve("safe"), "'<OBJECT SENSOR>");
        var positive = evaluate(safe);
        assertEquals(EligibilityStatus.ELIGIBLE, positive.eligibility());
        assertTrue(positive.outcomes().stream().anyMatch(o -> o.disposition() == RequirementDisposition.NOT_APPLICABLE
                && o.exclusion().isPresent()));
        var unsafe = single(root.resolve("unsafe"), "'<OBJECT SENSOR> <UNKNOWN-SYNTHETIC>");
        var blocked = evaluate(unsafe);
        assertEquals(EligibilityStatus.BLOCKED, blocked.eligibility());
        assertTrue(kinds(blocked).containsAll(Set.of(ReviewFindingKind.JUSTIFIED_EXCLUSION,
                ReviewFindingKind.UNCLASSIFIED_CONSTRUCT)));
        rejected(POLICY, unsafe, positive);
    }

    @Test void absentEmptyCategoryProofIsNotAnEstablishedEmptyPopulation() throws Exception {
        var current = single(root, "");
        var a = current.assessment().orElseThrow();
        var proofs = a.inventory().exhaustiveCategories().stream()
                .filter(p -> p.kind() != CoverageObligationKind.SYMBOLIC_REFERENCE).toList();
        var incomplete = new CompletenessAssessment(a.profile(), a.identity(), a.scope(),
                new ObligationInventory(a.inventory().obligations(), proofs), a.outcomes(),
                a.upstreamDiagnostics(), AssessmentExecutionStatus.COMPLETE, LanguageCoverageStatus.UNDETERMINED,
                "Independently omitted empty-category proof");
        var draft = ReviewAggregationInput.of(current.context(), incomplete);
        var input = bind(draft);
        var result = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(RequirementDisposition.UNDETERMINED, outcome(result, "REQ-CAP-05").disposition());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, result.review().upstreamCoverage().orElseThrow().coverage());
        rejected(POLICY, input, result);
    }

    @Test void contradictoryOptionalProducerEvidenceCannotBeReplacedByMatchingClaims() throws Exception {
        var current = single(root.resolve("first"), "");
        var other = single(root.resolve("second"), "<UNKNOWN-SYNTHETIC>");
        var draft = new ReviewAggregationInput(current.context(), current.assessment(), other.recognition(),
                current.semantic(), current.dependency(), Optional.empty());
        // Recompute the digest; matching digest claims do not repair foreign producer identity.
        var input = bind(draft);
        var result = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertTrue(kinds(result).contains(ReviewFindingKind.IDENTITY_MISMATCH));
        assertFalse(result.review().exhaustive());
        assertEquals(RequirementDisposition.UNDETERMINED, outcome(result, "REQ-PRE-01").disposition());
        links(result);
        rejected(POLICY, input, result);
    }
    @Test void failedAssessmentRetainsAlreadyKnownReviewEvidence() throws Exception {
        var current = single(root, "<UNKNOWN-SYNTHETIC> <OBJECT DEVICE (ACTION ABSENT)>");
        var original = assertInstanceOf(SemanticAnalysisResult.Success.class, current.semantic().orElseThrow()).model();
        var reference = original.references().getFirst();
        var contradictory = new SemanticAnalysisResult.Success(new SemanticModel(original.source(),
                original.declarations(), original.unacceptedCandidates(), original.symbolIndex(),
                List.of(reference, reference), original.semanticDiagnostics()));
        var recognition = current.recognition().orElseThrow();
        var assessment = new CompletenessAssessor().assess(contradictory, recognition);
        assertEquals(AssessmentExecutionStatus.FAILED, assessment.executionStatus());
        var input = interrupted(assessment, recognition, Optional.of(contradictory), current.dependency().orElseThrow());
        var result = evaluate(input);
        assertEquals(EligibilityStatus.BLOCKED, result.eligibility());
        assertEquals(new UpstreamCoverage(AssessmentExecutionStatus.FAILED, LanguageCoverageStatus.UNDETERMINED),
                result.review().upstreamCoverage().orElseThrow());
        assertTrue(kinds(result).contains(ReviewFindingKind.UNCLASSIFIED_CONSTRUCT));
        links(result);
        rejected(POLICY, input, result);
    }
}
