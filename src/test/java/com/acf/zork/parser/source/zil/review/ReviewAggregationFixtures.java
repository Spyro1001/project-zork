package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.util.*;

import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;

final class ReviewAggregationFixtures {
    private ReviewAggregationFixtures() {}

    static ObligationOutcome.Classified outcome(CoverageObligationKind kind, int offset,
                                                 String role, ConstructDisposition disposition) {
        var location = new CoverageLocation.SourceOccurrenceLocation(new SourceProvenance(0, span(ENTRY, offset)));
        var id = new CoverageObligationId(kind, location, role);
        var evidence = new CoverageEvidence(IMPORT, MANIFEST, AnalysisStage.STRUCTURAL, location,
                kind.contractId() + "." + role, "SYNTHETIC", "Independent fixture observation",
                Optional.empty(), Optional.empty(), List.of());
        var exclusion = switch (disposition) {
            case OUT_OF_SCOPE -> Optional.of(ExclusionRule.BEHAVIORAL_EVALUATION);
            case SUPPRESSED -> Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION);
            default -> Optional.<ExclusionRule>empty();
        };
        return new ObligationOutcome.Classified(id, disposition, List.of(evidence), "Independent fixture", exclusion);
    }

    static CompletenessAssessment assessment(List<ObligationOutcome> outcomes, List<SourceDiagnostic> diagnostics) {
        var ids = outcomes.stream().map(ObligationOutcome::id).toList();
        var proofs = Arrays.stream(CoverageObligationKind.values()).map(kind ->
                new ObligationInventory.CategoryEvidence(kind, ids.stream().filter(id -> id.kind() == kind).count(),
                        coverageEvidence(new CoverageLocation.PrerequisiteLocation(AnalysisStage.COMPLETENESS,
                                Optional.empty()), AnalysisStage.COMPLETENESS))).toList();
        boolean knownGap = outcomes.stream().anyMatch(o -> o instanceof ObligationOutcome.Classified c
                && (c.disposition() == ConstructDisposition.RECOGNIZED_UNSUPPORTED
                || c.disposition() == ConstructDisposition.UNCLASSIFIED));
        return new CompletenessAssessment(CoverageProfileIdentity.INITIAL, IMPORT, SCOPE,
                new ObligationInventory(ids, proofs), outcomes, diagnostics,
                AssessmentExecutionStatus.COMPLETE, knownGap ? LanguageCoverageStatus.PARTIAL
                : LanguageCoverageStatus.COMPLETE, "Independent fixture assessment");
    }

    static RecognitionResult recognition(List<ObligationOutcome> outcomes, List<SourceDiagnostic> diagnostics) {
        return new RecognitionResult(CoverageProfileIdentity.INITIAL, IMPORT, SCOPE,
                outcomes, diagnostics, RecognitionStatus.COMPLETE, "Independent fixture recognition");
    }

    static ReviewAggregationInput input(List<ObligationOutcome> outcomes, List<SourceDiagnostic> diagnostics) {
        return ReviewAggregationInput.of(MATCHING, assessment(outcomes, diagnostics));
    }

    static List<ReviewFinding> findings(ReviewReport report, ReviewFindingKind kind) {
        return report.findings().stream().filter(f -> f.kind() == kind).toList();
    }
}
