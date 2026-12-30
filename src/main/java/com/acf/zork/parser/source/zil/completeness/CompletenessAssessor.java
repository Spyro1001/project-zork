package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.util.*;

import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.PREREQUISITE_EVIDENCE;

/**
 * Task 7d assessment of existing evidence. The caller supplies both upstream
 * and recognition results; this facade never performs recognition or upstream
 * analysis, and never reads source files. All mutable work is invocation-local.
 */
public final class CompletenessAssessor {
    public CompletenessAssessment assess(SemanticAnalysisResult input, RecognitionResult recognition) {
        return assess(input, recognition, CompletenessLimits.DEFAULT);
    }

    public CompletenessAssessment assess(SemanticAnalysisResult input, RecognitionResult recognition, CompletenessLimits limits) {
        Objects.requireNonNull(input, "input");
        return new Session(input.identity(), CoverageScope.fromResolved(input.source()), input.diagnostics(),
                recognition, limits).run(input.source(), input instanceof SemanticAnalysisResult.Success success ? success.model() : null);
    }

    public CompletenessAssessment assess(IncludeResolutionResult input, RecognitionResult recognition) {
        return assess(input, recognition, CompletenessLimits.DEFAULT);
    }

    public CompletenessAssessment assess(IncludeResolutionResult input, RecognitionResult recognition, CompletenessLimits limits) {
        Objects.requireNonNull(input, "input");
        if (input instanceof IncludeResolutionResult.Success success) {
            return new Session(input.identity(), CoverageScope.fromResolved(success.source()), input.diagnostics(),
                    recognition, limits).run(success.source(), null);
        }
        var missing = input.diagnostics().stream().filter(IncludeDiagnostic.class::isInstance)
                .map(IncludeDiagnostic.class::cast).flatMap(d -> d.missingTarget().stream()).distinct().toList();
        return new Session(input.identity(), new CoverageScope(input.manifest(), List.of(), Optional.empty(), missing),
                input.diagnostics(), recognition, limits).run(null, null);
    }

    private static final class Session implements ObligationInventoryBuilder.Sink {
        private final ImportIdentity identity;
        private final CoverageScope scope;
        private final List<SourceDiagnostic> diagnostics;
        private final RecognitionResult recognition;
        private final int maxObligations;
        private long work;
        private final Map<CoverageObligationId, ObligationOutcome> outcomes = new LinkedHashMap<>();
        private final Set<CoverageObligationId> expected = new HashSet<>();
        private boolean reconciled = true;
        private boolean compatible;

        Session(ImportIdentity identity, CoverageScope scope, List<SourceDiagnostic> diagnostics,
                RecognitionResult recognition, CompletenessLimits limits) {
            this.identity = identity;
            this.scope = scope;
            this.diagnostics = CoverageValues.diagnostics(diagnostics);
            this.recognition = Objects.requireNonNull(recognition, "recognition");
            Objects.requireNonNull(limits, "limits");
            work = limits.maxWorkUnits();
            maxObligations = limits.maxObligations();
        }

        CompletenessAssessment run(ResolvedSource source, SemanticModel model) {
            AssessmentExecutionStatus execution;
            String reason;
            List<ObligationInventory.CategoryEvidence> proofs = List.of();
            compatible = identity.equals(recognition.identity()) && scope.equals(recognition.scope())
                    && diagnostics.equals(recognition.upstreamDiagnostics());
            try {
                // Admission of already-produced evidence is independently bounded
                // by maxObligations, even if no additional work can be undertaken.
                if (compatible) {
                    for (var outcome : recognition.outcomes()) {
                        admit(outcome);
                    }
                }
                prerequisite(AnalysisStage.SOURCE_IDENTITY, "source-identity", true,
                        "Manifest and import source identity agree");
                prerequisite(AnalysisStage.LEXICAL, "lexical-evidence", source != null,
                        "Accepted lexical evidence for the reachable population");
                prerequisite(AnalysisStage.STRUCTURAL, "structural-evidence", source != null,
                        "Accepted original syntax documents for the reachable population");
                prerequisite(AnalysisStage.DEPENDENCY, "dependency-population", source != null && scope.established(),
                        "Accepted dependency graph establishes the reachable and unreferenced partition");
                prerequisite(AnalysisStage.STATIC_SEMANTIC, "static-semantic-evidence", model != null,
                        "Accepted static semantic occurrence and reference inventories");
                prerequisite(AnalysisStage.COMPLETENESS, "recognition-evidence", compatible && recognition.completed(),
                        compatible ? "Recognition status: " + recognition.status().name()
                                : "Recognition identity, scope or diagnostic evidence does not match the upstream snapshot");

                new ObligationInventoryBuilder(this, model != null).enumerate(source, model, scope);

                // Every admitted occurrence is reconciled, including unexpected
                // identities: preserve their evidence but do not certify them.
                for (var entry : outcomes.entrySet()) {
                    charge();
                    if (!expected.contains(entry.getKey())) {
                        reconciled = false;
                        entry.setValue(new ObligationOutcome.EvidenceGap(entry.getKey(), entry.getValue().evidence(),
                                "Recognition outcome is not in the independently established inventory"));
                    }
                }
                boolean prerequisites = source != null && model != null && scope.established()
                        && compatible && recognition.completed();
                boolean noGaps = outcomes.values().stream().noneMatch(ObligationOutcome.EvidenceGap.class::isInstance);
                boolean exhaustive = prerequisites && reconciled && noGaps;
                prerequisite(AnalysisStage.COMPLETENESS, "assessment-evidence", exhaustive,
                        exhaustive ? "Independent obligation inventory and recognition outcomes reconcile exactly"
                                : "Independent inventory or positive outcome accounting is not established");
                if (exhaustive) {
                    var counts = new EnumMap<CoverageObligationKind, Long>(CoverageObligationKind.class);
                    for (var id : expected) {
                        charge();
                        counts.merge(id.kind(), 1L, Long::sum);
                    }
                    var evidence = new ArrayList<ObligationInventory.CategoryEvidence>();
                    for (var kind : CoverageObligationKind.values()) {
                        charge();
                        var location = new CoverageLocation.PrerequisiteLocation(AnalysisStage.COMPLETENESS, Optional.empty());
                        var proof = evidence(location, "inventory." + kind.contractId(), "EXHAUSTIVE_CATEGORY",
                                "Independent accepted-evidence enumeration and exact identity reconciliation completed");
                        evidence.add(new ObligationInventory.CategoryEvidence(kind, counts.getOrDefault(kind, 0L), proof));
                    }
                    proofs = List.copyOf(evidence);
                }
                execution = prerequisites ? AssessmentExecutionStatus.COMPLETE : AssessmentExecutionStatus.INCOMPLETE;
                reason = !prerequisites ? "Required upstream or recognition evidence unavailable or inconsistent"
                        : exhaustive ? "Assessment completed with exhaustive obligation accounting"
                        : "Assessment completed without exhaustive positive evidence";
            } catch (LimitExceeded exceeded) {
                execution = AssessmentExecutionStatus.INCOMPLETE;
                reason = exceeded.getMessage();
            } catch (InventoryConflict conflict) {
                execution = AssessmentExecutionStatus.FAILED;
                reason = conflict.getMessage();
            }
            var coverage = LanguageCoverageStatus.UNDETERMINED;
            if (execution == AssessmentExecutionStatus.COMPLETE && !proofs.isEmpty()) {
                boolean knownGap = outcomes.values().stream().anyMatch(outcome ->
                        outcome instanceof ObligationOutcome.Classified c &&
                                (c.disposition() == ConstructDisposition.RECOGNIZED_UNSUPPORTED
                                        || c.disposition() == ConstructDisposition.UNCLASSIFIED));
                coverage = knownGap ? LanguageCoverageStatus.PARTIAL : LanguageCoverageStatus.COMPLETE;
            }
            return new CompletenessAssessment(CoverageProfileIdentity.INITIAL, identity, scope,
                    new ObligationInventory(List.copyOf(outcomes.keySet()), proofs),
                    List.copyOf(outcomes.values()), diagnostics, execution, coverage, reason);
        }

        private void prerequisite(AnalysisStage stage, String role, boolean available, String observation) {
            charge();
            var location = new CoverageLocation.PrerequisiteLocation(stage, Optional.empty());
            var id = new CoverageObligationId(PREREQUISITE_EVIDENCE, location, role);
            if (!expected.add(id)) throw new InventoryConflict("Duplicate prerequisite obligation");
            var anchor = evidence(location, "CO-09." + role, "PREREQUISITE", observation);
            if (outcomes.containsKey(id)) {
                reconciled = false;
                var original = outcomes.get(id);
                outcomes.put(id, new ObligationOutcome.EvidenceGap(id, original.evidence(),
                        "Recognition unexpectedly supplied an assessor-owned prerequisite"));
            } else {
                admit(available
                        ? new ObligationOutcome.Classified(id, ConstructDisposition.SUPPORTED, List.of(anchor), observation, Optional.empty())
                        : new ObligationOutcome.EvidenceGap(id, List.of(anchor), "Required evidence not established: " + observation));
            }
        }

        private CoverageEvidence evidence(CoverageLocation.PrerequisiteLocation location, String rule, String context, String observation) {
            return new CoverageEvidence(identity, scope.manifest(), location.stage(), location, rule, context,
                    observation, Optional.empty(), Optional.empty(), List.of());
        }

        @Override public void charge() {
            if (work == 0) throw new LimitExceeded("Completeness work-unit budget exhausted");
            work--;
        }

        @Override public void expect(CoverageObligationId id, Optional<SemanticEvidence> anchor) {
            charge();
            if (!expected.add(id)) throw new InventoryConflict("Independent inventory encountered duplicate obligation identity");
            var outcome = outcomes.get(id);
            if (outcome == null) {
                reconciled = false;
                admit(new ObligationOutcome.EvidenceGap(id, List.of(), "Expected obligation has no recognition outcome"));
            } else if (outcome instanceof ObligationOutcome.Classified && outcome.evidence().stream().noneMatch(e ->
                    e.location().equals(id.location())
                            && e.ruleId().equals(id.kind().contractId() + "." + id.role())
                            && (anchor.isEmpty() || e.semanticEvidence().equals(anchor)))) {
                reconciled = false;
                outcomes.put(id, new ObligationOutcome.EvidenceGap(id, outcome.evidence(),
                        "Recognition evidence does not match the original obligation rule or semantic occurrence"));
            }
        }

        private void admit(ObligationOutcome outcome) {
            if (outcomes.size() == maxObligations) throw new LimitExceeded("Completeness obligation budget exhausted");
            if (outcomes.putIfAbsent(outcome.id(), outcome) != null) throw new InventoryConflict("Duplicate assessment outcome");
        }
    }

    private static final class LimitExceeded extends RuntimeException {
        LimitExceeded(String reason) { super(reason); }
    }
    private static final class InventoryConflict extends RuntimeException {
        InventoryConflict(String reason) { super(reason); }
    }
}
