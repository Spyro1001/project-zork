package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.completeness.CoverageLocation;
import java.util.*;

/** Snapshot of observed evidence and findings, not proof that discovery was
 * exhaustive. Document discovery order and original spans precede stable IDs. */
public record ReviewReport(EvidenceSnapshot observed, Optional<UpstreamCoverage> upstreamCoverage,
                           EvaluationExecutionStatus execution, boolean exhaustive,
                           List<EvidenceAnchor> evidence, List<ReviewFinding> findings,
                           ProcessingAccounting accounting, String rationale) {
    public ReviewReport {
        Objects.requireNonNull(observed, "observed");
        Objects.requireNonNull(upstreamCoverage, "upstreamCoverage");
        Objects.requireNonNull(execution, "execution");
        Objects.requireNonNull(accounting, "accounting");
        ReviewValues.nonblank(rationale, "rationale");
        ReviewValues.require(!exhaustive || execution == EvaluationExecutionStatus.COMPLETE,
                "Unfinished review cannot claim exhaustive findings");
        ReviewValues.require(accounting.exhaustedLimit().isEmpty()
                        || execution != EvaluationExecutionStatus.COMPLETE,
                "Exhausted review cannot claim completed execution");
        var order = evidenceOrder(observed);
        evidence = ReviewValues.ordered(evidence, EvidenceAnchor::id, order);
        var byEvidence = ReviewValues.index(evidence, EvidenceAnchor::id);
        var evidenceRanks = new HashMap<EvidenceId, Integer>();
        evidence.forEach(anchor -> evidenceRanks.put(anchor.id(), evidenceRanks.size()));
        findings = List.copyOf(findings);
        for (var finding : findings) {
            ReviewValues.require(byEvidence.keySet().containsAll(finding.evidence()),
                    "Finding contains an unknown evidence reference");
        }
        findings = ReviewValues.ordered(findings, ReviewFinding::id,
                Comparator.comparingInt((ReviewFinding finding) -> evidenceRanks.get(finding.primaryEvidence()))
                        .thenComparing(ReviewFinding::id));
    }
    /** Shared ordering for aggregation admission and canonical publication. */
    static Comparator<EvidenceAnchor> evidenceOrder(EvidenceSnapshot observed) {
        var ranks = new HashMap<SourcePath, Integer>();
        observed.scope().ifPresent(scope -> scope.reachableDocuments().forEach(path -> ranks.put(path, ranks.size())));
        return Comparator
                .comparingInt((EvidenceAnchor anchor) -> anchor.sourcePath()
                        .map(path -> ranks.getOrDefault(path, Integer.MAX_VALUE - 1)).orElse(Integer.MAX_VALUE))
                .thenComparing(anchor -> anchor.sourcePath().map(SourcePath::value).orElse(""))
                .thenComparingInt(anchor -> anchor.span().map(s -> s.start().offset()).orElse(Integer.MAX_VALUE))
                .thenComparingInt(anchor -> anchor.span().map(s -> s.end().offset()).orElse(Integer.MAX_VALUE))
                .thenComparingInt(anchor -> anchor instanceof EvidenceAnchor.Construct construct
                        && construct.obligation().location() instanceof CoverageLocation.SourceOccurrenceLocation occurrence
                        ? occurrence.provenance().expressionIndex() : Integer.MAX_VALUE)
                .thenComparingInt(anchor -> anchor.span().map(s -> s.start().line()).orElse(Integer.MAX_VALUE))
                .thenComparingInt(anchor -> anchor.span().map(s -> s.start().column()).orElse(Integer.MAX_VALUE))
                .thenComparingInt(anchor -> anchor.span().map(s -> s.end().line()).orElse(Integer.MAX_VALUE))
                .thenComparingInt(anchor -> anchor.span().map(s -> s.end().column()).orElse(Integer.MAX_VALUE))
                .thenComparingInt(anchor -> anchor.analysisStage().map(Enum::ordinal).orElse(Integer.MAX_VALUE))
                .thenComparing(anchor -> anchor instanceof EvidenceAnchor.Construct construct
                        ? construct.obligation().kind().contractId() : "")
                .thenComparing(anchor -> anchor instanceof EvidenceAnchor.Construct construct
                        ? construct.obligation().role() : "")
                .thenComparing(EvidenceAnchor::id);
    }
}
