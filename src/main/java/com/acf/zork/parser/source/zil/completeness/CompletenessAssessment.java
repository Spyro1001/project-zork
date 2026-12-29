package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Passive snapshot of supplied coverage evidence and status. Validation checks
 * model consistency only; it never discovers obligations, evaluates rules, or
 * decides whether the producer's evidence truthfully establishes exhaustiveness. */
public record CompletenessAssessment(CoverageProfileIdentity profile, ImportIdentity identity,
                                     CoverageScope scope, ObligationInventory inventory,
                                     List<ObligationOutcome> outcomes, List<SourceDiagnostic> upstreamDiagnostics,
                                     AssessmentExecutionStatus executionStatus, LanguageCoverageStatus coverageStatus,
                                     String executionRationale) {
    public CompletenessAssessment {
        Objects.requireNonNull(profile, "profile");
        if (!CoverageProfileIdentity.INITIAL.equals(profile)) {
            throw new IllegalArgumentException("Assessment validates the approved 1.0.0 contract only");
        }
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(inventory, "inventory");
        outcomes = List.copyOf(outcomes);
        upstreamDiagnostics = CoverageValues.diagnostics(upstreamDiagnostics);
        Objects.requireNonNull(executionStatus, "executionStatus");
        Objects.requireNonNull(coverageStatus, "coverageStatus");
        CoverageValues.nonblank(executionRationale, "executionRationale");
        if (!identity.source().equals(scope.manifest().source())) {
            throw new IllegalArgumentException("Manifest and import source identities must match");
        }

        var manifestPaths = new HashSet<>(scope.manifest().files().stream().map(SourceFileEntry::path).toList());
        var reachable = new HashSet<>(scope.reachableDocuments());
        var unavailable = new HashSet<>(scope.unavailableRequiredDocuments());
        var diagnostics = new HashSet<>(upstreamDiagnostics);
        for (var diagnostic : upstreamDiagnostics) {
            if (!manifestPaths.contains(diagnostic.span().sourcePath())) {
                throw new IllegalArgumentException("Upstream diagnostic must identify a manifest document");
            }
        }

        var ids = new HashSet<>(inventory.obligations());
        for (var id : ids) requireLocation(id.location(), scope.established(), manifestPaths, reachable, unavailable);
        for (var proof : inventory.exhaustiveCategories()) {
            requireEvidence(proof.evidence(), identity, scope.manifest(), scope.established(), manifestPaths, reachable, unavailable, diagnostics);
        }
        var seen = new HashSet<CoverageObligationId>();
        boolean knownGap = false;
        boolean evidenceGap = false;
        for (var outcome : outcomes) {
            if (!ids.contains(outcome.id()) || !seen.add(outcome.id())) {
                throw new IllegalArgumentException("Every outcome must identify a unique inventoried obligation");
            }
            for (var evidence : outcome.evidence()) {
                requireEvidence(evidence, identity, scope.manifest(), scope.established(), manifestPaths, reachable, unavailable, diagnostics);
            }
            switch (outcome) {
                case ObligationOutcome.EvidenceGap ignored -> evidenceGap = true;
                case ObligationOutcome.Classified classified -> {
                    if (classified.disposition() == ConstructDisposition.RECOGNIZED_UNSUPPORTED
                            || classified.disposition() == ConstructDisposition.UNCLASSIFIED) knownGap = true;
                }
            }
        }
        boolean allOutcomes = seen.size() == ids.size();
        if (executionStatus == AssessmentExecutionStatus.COMPLETE && !allOutcomes) {
            throw new IllegalArgumentException("Completed execution must account for every discovered obligation");
        }
        // All current upstream ERROR codes prevent authoritative publication
        // of the corresponding stage. This is a prerequisite protection, not
        // conversion of source diagnostics into unsupported language constructs.
        boolean fatalUpstream = upstreamDiagnostics.stream().anyMatch(d -> d.severity() == DiagnosticSeverity.ERROR);
        boolean established = scope.established() && inventory.hasExhaustivenessEvidence() && allOutcomes
                && !evidenceGap && !fatalUpstream;
        if (executionStatus != AssessmentExecutionStatus.COMPLETE) {
            if (coverageStatus != LanguageCoverageStatus.UNDETERMINED) {
                throw new IllegalArgumentException("Unfinished assessment cannot certify language coverage");
            }
        } else if (!established) {
            if (coverageStatus != LanguageCoverageStatus.UNDETERMINED) {
                throw new IllegalArgumentException("Unestablished population or missing evidence prevents certification");
            }
        } else if (coverageStatus != (knownGap ? LanguageCoverageStatus.PARTIAL : LanguageCoverageStatus.COMPLETE)) {
            throw new IllegalArgumentException("Coverage status contradicts supplied exhaustive outcomes");
        }

        // Ordering of assessment obligations is independent of the order in which
        // a producer supplies outcomes. Preserve upstream diagnostic tie order.
        Map<SourcePath, Integer> rank = new HashMap<>();
        scope.reachableDocuments().forEach(path -> rank.put(path, rank.size()));
        Comparator<CoverageObligationId> order = Comparator
                .comparingInt((CoverageObligationId id) -> id.location().sourcePath()
                        .map(path -> rank.getOrDefault(path, Integer.MAX_VALUE - 1)).orElse(Integer.MAX_VALUE))
                .thenComparing(id -> id.location().sourcePath().map(SourcePath::value).orElse(""))
                .thenComparingInt(id -> offset(id.location(), true))
                .thenComparingInt(id -> offset(id.location(), false))
                .thenComparingInt(id -> expressionIndex(id.location()))
                .thenComparingInt(id -> coordinate(id.location(), true, true))
                .thenComparingInt(id -> coordinate(id.location(), true, false))
                .thenComparingInt(id -> coordinate(id.location(), false, true))
                .thenComparingInt(id -> coordinate(id.location(), false, false))
                .thenComparing(id -> id.location() instanceof CoverageLocation.PrerequisiteLocation prerequisite
                        ? prerequisite.stage().name() : "")
                .thenComparing(id -> id.kind().contractId())
                .thenComparing(CoverageObligationId::role);
        inventory = new ObligationInventory(inventory.obligations().stream().sorted(order).toList(),
                inventory.exhaustiveCategories());
        outcomes = outcomes.stream().sorted(Comparator.comparing(ObligationOutcome::id, order)).toList();
    }

    private static int offset(CoverageLocation location, boolean start) {
        if (location instanceof CoverageLocation.SourceOccurrenceLocation occurrence) {
            var span = occurrence.provenance().span();
            return start ? span.start().offset() : span.end().offset();
        }
        return Integer.MAX_VALUE;
    }

    private static int coordinate(CoverageLocation location, boolean start, boolean line) {
        if (location instanceof CoverageLocation.SourceOccurrenceLocation occurrence) {
            var span = occurrence.provenance().span();
            var position = start ? span.start() : span.end();
            return line ? position.line() : position.column();
        }
        return Integer.MAX_VALUE;
    }

    private static int expressionIndex(CoverageLocation location) {
        return location instanceof CoverageLocation.SourceOccurrenceLocation occurrence
                ? occurrence.provenance().expressionIndex() : Integer.MAX_VALUE;
    }

    private static void requireLocation(CoverageLocation location, boolean established, Set<SourcePath> manifest,
                                        Set<SourcePath> reachable, Set<SourcePath> unavailable) {
        location.sourcePath().ifPresent(path -> {
            if (location instanceof CoverageLocation.SourceOccurrenceLocation) {
                if (!manifest.contains(path) || unavailable.contains(path) || (established && !reachable.contains(path))) {
                    throw new IllegalArgumentException("Occurrence must identify an available document in the assessed population");
                }
            } else if (!manifest.contains(path) && !unavailable.contains(path)) {
                throw new IllegalArgumentException("Prerequisite path must identify inventory or a known unavailable required document");
            }
        });
    }

    private static void requireEvidence(CoverageEvidence evidence, ImportIdentity identity, SourceManifest sourceManifest, boolean established,
                                        Set<SourcePath> manifest, Set<SourcePath> reachable, Set<SourcePath> unavailable,
                                        Set<SourceDiagnostic> diagnostics) {
        if (!identity.equals(evidence.identity()) || !sourceManifest.equals(evidence.manifest())) {
            throw new IllegalArgumentException("Evidence belongs to a different import identity");
        }
        requireLocation(evidence.location(), established, manifest, reachable, unavailable);
        if (!diagnostics.containsAll(evidence.diagnostics())) {
            throw new IllegalArgumentException("Evidence diagnostics must be retained in the assessment");
        }
    }
}
