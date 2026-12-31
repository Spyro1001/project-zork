package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnostic;
import com.acf.zork.parser.source.zil.verification.SourceVerificationFailure;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Original typed evidence, with a stable identity within the review.
 * A stage, policy or identity anchor does not invent source coordinates.
 * Observations from incompatible snapshots may be retained for blocked reviews
 * but must not be used as matching evidence of positive eligibility. */
public sealed interface EvidenceAnchor permits EvidenceAnchor.Construct, EvidenceAnchor.Integrity,
        EvidenceAnchor.Stage, EvidenceAnchor.Identity, EvidenceAnchor.Policy {
    EvidenceId id();
    EvidenceSnapshot snapshot();
    Optional<SourcePath> sourcePath();
    Optional<SourceSpan> span();
    Optional<AnalysisStage> analysisStage();

    default Optional<String> spanUnavailableReason() {
        return span().isPresent() ? Optional.empty() : Optional.of("No original source occurrence identified");
    }

    /** Inventory obligation and its unmodified upstream outcome, if available. */
    record Construct(EvidenceId id, EvidenceSnapshot snapshot, CoverageObligationId obligation,
                     Optional<ObligationOutcome> outcome) implements EvidenceAnchor {
        public Construct {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(snapshot, "snapshot");
            Objects.requireNonNull(obligation, "obligation");
            Objects.requireNonNull(outcome, "outcome");
            outcome.ifPresent(value -> {
                ReviewValues.require(obligation.equals(value.id()), "Outcome must identify the original obligation");
                value.evidence().forEach(evidence -> requireOrigin(snapshot, evidence));
            });
        }
        @Override public Optional<SourcePath> sourcePath() { return obligation.location().sourcePath(); }
        @Override public Optional<SourceSpan> span() {
            return obligation.location() instanceof CoverageLocation.SourceOccurrenceLocation location
                    ? Optional.of(location.provenance().span()) : Optional.empty();
        }
        @Override public Optional<AnalysisStage> analysisStage() {
            return Optional.of(obligation.location() instanceof CoverageLocation.PrerequisiteLocation location
                    ? location.stage() : AnalysisStage.COMPLETENESS);
        }
        @Override public Optional<String> spanUnavailableReason() {
            return obligation.location() instanceof CoverageLocation.PrerequisiteLocation location
                    ? Optional.of(location.spanUnavailableReason()) : Optional.empty();
        }
    }

    /** The original semantic diagnostic code, severity and span remain intact.
     * An optional upstream semantic observation may identify the affected site. */
    record Integrity(EvidenceId id, EvidenceSnapshot snapshot, SemanticDiagnostic diagnostic,
                     Optional<SemanticEvidence> observation) implements EvidenceAnchor {
        public Integrity {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(snapshot, "snapshot");
            Objects.requireNonNull(diagnostic, "diagnostic");
            Objects.requireNonNull(observation, "observation");
            observation.ifPresent(value -> ReviewValues.require(
                    value.provenance().span().sourcePath().equals(diagnostic.span().sourcePath()),
                    "Integrity observation must refer to the diagnostic document"));
        }
        @Override public Optional<SourcePath> sourcePath() { return Optional.of(diagnostic.span().sourcePath()); }
        @Override public Optional<SourceSpan> span() { return Optional.of(diagnostic.span()); }
        @Override public Optional<AnalysisStage> analysisStage() { return Optional.of(AnalysisStage.STATIC_SEMANTIC); }
    }

    record Stage(EvidenceId id, EvidenceSnapshot snapshot, StageObservation observation) implements EvidenceAnchor {
        public Stage {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(snapshot, "snapshot");
            Objects.requireNonNull(observation, "observation");
            switch (observation) {
                case StageObservation.Proof proof -> requireOrigin(snapshot, proof.evidence());
                case StageObservation.Population population -> requireOrigin(snapshot, population.proof().evidence());
                default -> { }
            }
        }
        @Override public Optional<SourcePath> sourcePath() { return observation.sourcePath(); }
        @Override public Optional<SourceSpan> span() { return observation.span(); }
        @Override public Optional<AnalysisStage> analysisStage() { return Optional.of(observation.stage()); }
        @Override public Optional<String> spanUnavailableReason() {
            return span().isPresent() ? Optional.empty() : Optional.of("Stage evidence has no original occurrence");
        }
    }

    /** Expected and observed identity values, retaining missing or conflicting claims. */
    record Identity(EvidenceId id, EligibilityContext context, IdentityField field) implements EvidenceAnchor {
        public Identity {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(context, "context");
            Objects.requireNonNull(field, "field");
        }
        /** Structural comparison of this one identity field, not a verification claim.
         * A known matching field can be retained even if another field is unavailable. */
        public boolean fieldMatches() {
            var expected = context.expected();
            var observed = context.observed();
            return switch (field) {
                case SOURCE -> knownMatch(expected.source(), observed.source());
                case IMPORTER -> knownMatch(expected.importer(), observed.importer());
                case COVERAGE_PROFILE -> knownMatch(expected.profile(), observed.profile());
                case EVIDENCE_SCOPE -> knownMatch(expected.scope(), observed.scope());
                case EVIDENCE_DIGEST -> knownMatch(expected.evidenceDigest(), observed.evidenceDigest());
            };
        }
        private static boolean knownMatch(Optional<?> expected, Optional<?> observed) {
            return expected.isPresent() && expected.equals(observed);
        }
        @Override public EvidenceSnapshot snapshot() { return context.observed(); }
        @Override public Optional<SourcePath> sourcePath() { return Optional.empty(); }
        @Override public Optional<SourceSpan> span() { return Optional.empty(); }
        @Override public Optional<AnalysisStage> analysisStage() { return Optional.empty(); }
    }

    enum IdentityField { SOURCE, IMPORTER, COVERAGE_PROFILE, EVIDENCE_SCOPE, EVIDENCE_DIGEST }

    /** Identifies a contract rule, not positive evidence of its applicability. */
    record Policy(EvidenceId id, EvidenceSnapshot snapshot, PolicyIdentity policy,
                  RequirementId requirement, Optional<ExclusionRule> exclusion) implements EvidenceAnchor {
        public Policy {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(snapshot, "snapshot");
            Objects.requireNonNull(policy, "policy");
            Objects.requireNonNull(requirement, "requirement");
            Objects.requireNonNull(exclusion, "exclusion");
        }
        @Override public Optional<SourcePath> sourcePath() { return Optional.empty(); }
        @Override public Optional<SourceSpan> span() { return Optional.empty(); }
        @Override public Optional<AnalysisStage> analysisStage() { return Optional.empty(); }
    }

    /** Typed stage observations preserve upstream positive proofs, findings and
     * unavailable stages without forcing all cases into a single nullable record. */
    sealed interface StageObservation permits StageObservation.Proof, StageObservation.Population,
            StageObservation.DiagnosticFinding, StageObservation.DiagnosticAlternatives,
            StageObservation.VerificationFailure, StageObservation.Unavailable {
        AnalysisStage stage();
        Optional<SourcePath> sourcePath();
        default Optional<SourceSpan> span() { return Optional.empty(); }

        record Proof(CoverageEvidence evidence) implements StageObservation {
            public Proof {
                Objects.requireNonNull(evidence, "evidence");
                ReviewValues.require(evidence.location() instanceof CoverageLocation.PrerequisiteLocation,
                        "Stage proof must identify a prerequisite");
            }
            @Override public AnalysisStage stage() { return evidence.stage(); }
            @Override public Optional<SourcePath> sourcePath() { return evidence.location().sourcePath(); }
        }

        record Population(ObligationInventory.CategoryEvidence proof) implements StageObservation {
            public Population { Objects.requireNonNull(proof, "proof"); }
            @Override public AnalysisStage stage() { return proof.evidence().stage(); }
            @Override public Optional<SourcePath> sourcePath() { return proof.evidence().location().sourcePath(); }
        }

        record DiagnosticFinding(SourceDiagnostic diagnostic) implements StageObservation {
            public DiagnosticFinding {
                Objects.requireNonNull(diagnostic, "diagnostic");
                diagnosticStage(diagnostic); // refuse unknown potentially mutable implementations
            }
            @Override public AnalysisStage stage() { return diagnosticStage(diagnostic); }
            @Override public Optional<SourcePath> sourcePath() { return Optional.of(diagnostic.span().sourcePath()); }
            @Override public Optional<SourceSpan> span() { return Optional.of(diagnostic.span()); }
        }

        /** Different original diagnostic payloads with exactly the same
         * upstream typed coordinates. Wording is retained, not an identity
         * discriminator. No assertion that any wording is more authoritative. */
        record DiagnosticAlternatives(List<SourceDiagnostic> diagnostics) implements StageObservation {
            public DiagnosticAlternatives {
                diagnostics = List.copyOf(diagnostics);
                ReviewValues.require(diagnostics.size() >= 2
                                && diagnostics.stream().distinct().count() == diagnostics.size(),
                        "Diagnostic alternatives require distinct original observations");
                String key = ReviewKeys.diagnostic(diagnostics.getFirst());
                ReviewValues.require(diagnostics.stream().allMatch(d -> ReviewKeys.diagnostic(d).equals(key)),
                        "Diagnostic alternatives must identify the same typed observation");
                diagnostics = diagnostics.stream().sorted(java.util.Comparator.comparing(SourceDiagnostic::message)).toList();
            }
            @Override public AnalysisStage stage() { return diagnosticStage(diagnostics.getFirst()); }
            @Override public Optional<SourcePath> sourcePath() { return Optional.of(diagnostics.getFirst().span().sourcePath()); }
            @Override public Optional<SourceSpan> span() { return Optional.of(diagnostics.getFirst().span()); }
        }

        record VerificationFailure(SourceVerificationFailure failure) implements StageObservation {
            public VerificationFailure { Objects.requireNonNull(failure, "failure"); }
            @Override public AnalysisStage stage() { return AnalysisStage.SOURCE_IDENTITY; }
            @Override public Optional<SourcePath> sourcePath() { return failure.path(); }
        }

        record Unavailable(AnalysisStage stage, Optional<SourcePath> sourcePath,
                           BlockingReason reason, String rationale) implements StageObservation {
            public Unavailable {
                Objects.requireNonNull(stage, "stage");
                Objects.requireNonNull(sourcePath, "sourcePath");
                Objects.requireNonNull(reason, "reason");
                ReviewValues.require(reason == BlockingReason.MISSING_EVIDENCE
                                || reason == BlockingReason.FAILED_STAGE || reason == BlockingReason.INCOMPLETE_STAGE
                                || reason == BlockingReason.RESOURCE_EXHAUSTION
                                || reason == BlockingReason.CONTRADICTORY_EVIDENCE,
                        "Unavailable stage requires an appropriate reason");
                ReviewValues.nonblank(rationale, "rationale");
            }
        }
    }

    private static AnalysisStage diagnosticStage(SourceDiagnostic diagnostic) {
        return switch (diagnostic) {
            case Diagnostic ignored -> AnalysisStage.LEXICAL;
            case SyntaxDiagnostic ignored -> AnalysisStage.STRUCTURAL;
            case IncludeDiagnostic ignored -> AnalysisStage.DEPENDENCY;
            case SemanticDiagnostic ignored -> AnalysisStage.STATIC_SEMANTIC;
            default -> throw new IllegalArgumentException("Unknown diagnostic implementation");
        };
    }

    private static void requireOrigin(EvidenceSnapshot snapshot, CoverageEvidence evidence) {
        ReviewValues.require(snapshot.source().filter(s -> !s.equals(evidence.identity().source())).isEmpty()
                        && snapshot.importer().filter(t -> !t.equals(evidence.identity().tool())).isEmpty()
                        && snapshot.scope().filter(s -> !s.manifest().equals(evidence.manifest())).isEmpty(),
                "Evidence origin contradicts its own snapshot");
    }
}
