package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ImportIdentity;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Recognition evidence only: no category-exhaustiveness claim, aggregated
 * coverage status or completeness assessment. A normally completed walk is
 * distinct from proof that all applicable obligations have been inventoried. */
public record RecognitionResult(CoverageProfileIdentity profile, ImportIdentity identity,
                                CoverageScope scope, List<ObligationOutcome> outcomes,
                                List<SourceDiagnostic> upstreamDiagnostics,
                                RecognitionStatus status, String rationale) {
    public RecognitionResult {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(status, "status");
        CoverageValues.nonblank(rationale, "rationale");
        if (!CoverageProfileIdentity.INITIAL.equals(profile) || !identity.source().equals(scope.manifest().source())) {
            throw new IllegalArgumentException("Recognition must use the approved contract and matching source identity");
        }
        upstreamDiagnostics = CoverageValues.diagnostics(upstreamDiagnostics);
        outcomes = List.copyOf(outcomes);
        var ranks = new HashMap<SourcePath, Integer>();
        scope.reachableDocuments().forEach(path -> ranks.put(path, ranks.size()));
        var inventory = new HashSet<SourcePath>();
        scope.manifest().files().forEach(file -> inventory.add(file.path()));
        var unavailable = new HashSet<>(scope.unavailableRequiredDocuments());
        var ids = new HashSet<CoverageObligationId>();
        var diagnostics = new HashSet<>(upstreamDiagnostics);
        for (var outcome : outcomes) {
            if (!ids.add(outcome.id())) throw new IllegalArgumentException("Duplicate recognized obligation");
            requireLocation(outcome.id().location(), ranks.keySet(), inventory, unavailable);
            for (var evidence : outcome.evidence()) {
                requireLocation(evidence.location(), ranks.keySet(), inventory, unavailable);
                if (!identity.equals(evidence.identity()) || !scope.manifest().equals(evidence.manifest())
                        || !diagnostics.containsAll(evidence.diagnostics())) {
                    throw new IllegalArgumentException("Recognition must retain its original evidence");
                }
            }
        }
        if (status == RecognitionStatus.COMPLETE && (!scope.established()
                || outcomes.stream().anyMatch(ObligationOutcome.EvidenceGap.class::isInstance)
                || upstreamDiagnostics.stream().anyMatch(d -> d.severity() == DiagnosticSeverity.ERROR))) {
            throw new IllegalArgumentException("Missing required evidence prevents completed recognition");
        }
        Comparator<CoverageObligationId> order = Comparator
                .comparingInt((CoverageObligationId id) -> id.location().sourcePath()
                        .map(path -> ranks.getOrDefault(path, Integer.MAX_VALUE - 1)).orElse(Integer.MAX_VALUE))
                .thenComparing(id -> id.location().sourcePath().map(SourcePath::value).orElse(""))
                .thenComparingInt(id -> offset(id.location(), true))
                .thenComparingInt(id -> offset(id.location(), false))
                .thenComparingInt(id -> id.location() instanceof CoverageLocation.SourceOccurrenceLocation occurrence
                        ? occurrence.provenance().expressionIndex() : Integer.MAX_VALUE)
                .thenComparing(id -> id.location() instanceof CoverageLocation.PrerequisiteLocation prerequisite
                        ? prerequisite.stage().name() : "")
                .thenComparing(id -> id.kind().contractId())
                .thenComparing(CoverageObligationId::role);
        outcomes = outcomes.stream().sorted(Comparator.comparing(ObligationOutcome::id, order)).toList();
    }

    public boolean completed() { return status == RecognitionStatus.COMPLETE; }

    private static void requireLocation(CoverageLocation location, Set<SourcePath> reachable,
                                        Set<SourcePath> inventory, Set<SourcePath> unavailable) {
        location.sourcePath().ifPresent(path -> {
            boolean valid = location instanceof CoverageLocation.SourceOccurrenceLocation
                    ? reachable.contains(path) : inventory.contains(path) || unavailable.contains(path);
            if (!valid) throw new IllegalArgumentException("Recognition location is outside the supplied source population");
        });
    }

    private static int offset(CoverageLocation location, boolean start) {
        if (location instanceof CoverageLocation.SourceOccurrenceLocation occurrence) {
            var span = occurrence.provenance().span();
            return start ? span.start().offset() : span.end().offset();
        }
        return Integer.MAX_VALUE;
    }
}
