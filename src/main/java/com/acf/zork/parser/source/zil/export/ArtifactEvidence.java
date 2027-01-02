package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Non-content-bearing typed representation of original review anchors.
 * No upstream SemanticEvidence, SourceDiagnostic or arbitrary rationale. */
public sealed interface ArtifactEvidence permits ArtifactEvidence.Construct,
        ArtifactEvidence.Integrity, ArtifactEvidence.Stage, ArtifactEvidence.Identity, ArtifactEvidence.Policy {
    Anchor anchor();
    default EvidenceId id() { return anchor().id(); }
    default ArtifactOriginId origin() { return anchor().origin(); }
    default ArtifactLocation location() { return anchor().location(); }

    record Anchor(EvidenceId id, ArtifactOriginId origin, ArtifactLocation location) {
        public Anchor {
            tag(Objects.requireNonNull(id).value()); Objects.requireNonNull(origin); Objects.requireNonNull(location);
        }
    }
    sealed interface SemanticKind permits DeclarationObservation, PropertyObservation, ExpressionObservation, ReferenceObservation {}
    record DeclarationObservation(DeclarationKind kind, DeclarationContext context) implements SemanticKind {
        public DeclarationObservation { Objects.requireNonNull(kind); Objects.requireNonNull(context); }
    }
    record PropertyObservation(PropertyRole role, PropertyDisposition disposition) implements SemanticKind {
        public PropertyObservation { new PropertyClassification(role,disposition); }
    }
    record ExpressionObservation(ExpressionKind kind) implements SemanticKind {
        public ExpressionObservation { Objects.requireNonNull(kind); }
    }
    record ReferenceObservation(SymbolDomain domain, Optional<InventoryPopulation.ReferenceFacet> resolution) implements SemanticKind {
        public ReferenceObservation { Objects.requireNonNull(domain); Objects.requireNonNull(resolution); }
    }

    record Proof(AnalysisStage stage, ArtifactLocation location, String ruleId, String context,
                 Optional<ArtifactLocation.SpanLocation> declaration, Optional<SemanticKind> semantic,
                 List<ArtifactDiagnosticId> diagnostics) {
        public Proof {
            Objects.requireNonNull(stage); Objects.requireNonNull(location); tag(ruleId); tag(context);
            Objects.requireNonNull(declaration); Objects.requireNonNull(semantic);
            diagnostics = sortedUnique(diagnostics);
            if (declaration.isPresent() || semantic.isPresent()) {
                var at = occurrence(location);
                declaration.ifPresent(owner -> require(owner.expressionIndex().equals(at.expressionIndex())
                        && owner.span().sourcePath().equals(at.span().sourcePath())
                        && owner.span().start().offset() <= at.span().start().offset()
                        && owner.span().end().offset() >= at.span().end().offset(), "Declaration proof must contain occurrence"));
            }
        }
        void charge(Budget b) {
            b.records(1); b.string(stage.name()); b.location(location); b.string(ruleId); b.string(context);
            declaration.ifPresent(b::location);
            semantic.ifPresent(s -> chargeSemantic(s,b));
            b.links(diagnostics.size()); b.sort(diagnostics.size()); diagnostics.forEach(d -> b.string(d.value()));
        }
    }
    sealed interface Outcome permits Pending, Classified, Gap {}
    record Pending() implements Outcome {}
    record Classified(ConstructDisposition disposition, Optional<ExclusionRule> exclusion,
                      List<Proof> proofs) implements Outcome {
        public Classified {
            Objects.requireNonNull(disposition); Objects.requireNonNull(exclusion); proofs = copy(proofs);
            require(!proofs.isEmpty() && (disposition == ConstructDisposition.OUT_OF_SCOPE || disposition == ConstructDisposition.SUPPRESSED)
                    == exclusion.isPresent() && exclusion.filter(x -> x.disposition() != disposition).isEmpty(),
                    "Classified outcome requires consistent exclusion and evidence");
        }
    }
    record Gap(List<Proof> proofs) implements Outcome {
        public Gap { proofs = copy(proofs); }
    }
    record Construct(Anchor anchor, CoverageObligationKind kind, String role, AnalysisStage stage,
                     Outcome outcome) implements ArtifactEvidence {
        public Construct {
            Objects.requireNonNull(anchor); Objects.requireNonNull(kind); tag(role);
            Objects.requireNonNull(stage); Objects.requireNonNull(outcome);
            if (kind == CoverageObligationKind.PREREQUISITE_EVIDENCE) {
                require(!(anchor.location() instanceof ArtifactLocation.SpanLocation), "Prerequisite cannot invent an occurrence");
            } else {
                occurrence(anchor.location());
                require(stage == AnalysisStage.COMPLETENESS, "Construct occurrence belongs to completeness stage");
            }
            if (outcome instanceof Classified c) {
                require(c.proofs().stream().anyMatch(p -> p.location().equals(anchor.location())), "Classification needs original location evidence");
                require(kind != CoverageObligationKind.PREREQUISITE_EVIDENCE || c.disposition() == ConstructDisposition.SUPPORTED,
                        "Unmet prerequisites are gaps");
            }
        }
    }
    record Integrity(Anchor anchor, ArtifactDiagnosticId diagnostic, Optional<SemanticKind> observation) implements ArtifactEvidence {
        public Integrity { Objects.requireNonNull(anchor); Objects.requireNonNull(diagnostic); Objects.requireNonNull(observation); }
    }
    sealed interface StageDetail permits StageProof, PopulationProof, DiagnosticObservation, StageUnavailable {}
    record StageProof(Proof proof) implements StageDetail { public StageProof { Objects.requireNonNull(proof); } }
    record PopulationProof(CoverageObligationKind kind, long accountedCount, Proof proof) implements StageDetail {
        public PopulationProof { Objects.requireNonNull(kind); Objects.requireNonNull(proof); require(accountedCount >= 0, "Negative population proof"); }
    }
    /** Alternatives retain distinguishable diagnostic occurrence identities. */
    record DiagnosticObservation(List<ArtifactDiagnosticId> diagnostics, boolean alternatives) implements StageDetail {
        public DiagnosticObservation {
            diagnostics = sortedUnique(diagnostics);
            require(alternatives ? diagnostics.size() >= 2 : diagnostics.size() == 1, "Incorrect diagnostic observation population");
        }
    }
    record StageUnavailable(BlockingReason reason) implements StageDetail {
        public StageUnavailable {
            Objects.requireNonNull(reason);
            require(switch (reason) {
                case MISSING_EVIDENCE, FAILED_STAGE, INCOMPLETE_STAGE, RESOURCE_EXHAUSTION, CONTRADICTORY_EVIDENCE -> true;
                default -> false;
            }, "Invalid unavailable stage reason");
        }
    }
    record Stage(Anchor anchor, AnalysisStage stage, StageDetail detail) implements ArtifactEvidence {
        public Stage {
            Objects.requireNonNull(anchor); Objects.requireNonNull(stage); Objects.requireNonNull(detail);
            if (detail instanceof StageProof p) require(p.proof().stage() == stage && p.proof().location().equals(anchor.location())
                    && !(anchor.location() instanceof ArtifactLocation.SpanLocation), "Stage proof mismatch");
            if (detail instanceof PopulationProof p) require(p.proof().stage() == stage && p.proof().location().equals(anchor.location()),
                    "Population proof mismatch");
            if (detail instanceof StageUnavailable) require(!(anchor.location() instanceof ArtifactLocation.SpanLocation),
                    "Unavailable stage has no occurrence");
        }
    }
    record Identity(Anchor anchor, ArtifactOriginId expected, EvidenceAnchor.IdentityField field) implements ArtifactEvidence {
        public Identity {
            Objects.requireNonNull(anchor); Objects.requireNonNull(expected); Objects.requireNonNull(field);
            require(anchor.location() instanceof ArtifactLocation.UnavailableLocation u
                    && u.reason() == ArtifactLocation.UnavailableReason.IDENTITY_COMPARISON, "Identity comparison has no source location");
        }
    }
    record Policy(Anchor anchor, PolicyIdentity policy, RequirementId requirement,
                  Optional<ExclusionRule> exclusion) implements ArtifactEvidence {
        public Policy {
            Objects.requireNonNull(anchor); Objects.requireNonNull(policy); tag(Objects.requireNonNull(requirement).value());
            Objects.requireNonNull(exclusion);
            if (policy.equals(StrictStaticReferencePolicy.ID)) {
                var known = StrictStaticReferencePolicy.POLICY.requirements().stream()
                        .filter(r -> r.id().equals(requirement)).findFirst();
                require(known.isPresent() && exclusion.map(known.orElseThrow().allowedExclusions()::contains).orElse(true),
                        "Unknown strict-policy requirement or exclusion");
            }
            require(anchor.location() instanceof ArtifactLocation.UnavailableLocation u
                    && u.reason() == ArtifactLocation.UnavailableReason.POLICY_RULE, "Policy rule has no source location");
        }
    }

    static List<Proof> proofs(Outcome outcome) {
        return switch (outcome) {
            case Classified c -> c.proofs();
            case Gap g -> g.proofs();
            case Pending ignored -> List.of();
        };
    }
    private static void chargeSemantic(SemanticKind s, Budget b) {
        b.records(1);
        switch (s) {
            case DeclarationObservation d -> { b.string(d.kind().name()); b.string(d.context().name()); }
            case PropertyObservation p -> { b.string(p.role().name()); b.string(p.disposition().name()); }
            case ExpressionObservation e -> b.string(e.kind().name());
            case ReferenceObservation r -> { b.string(r.domain().name()); r.resolution().ifPresent(x -> b.string(x.name())); }
        }
    }
    static void chargePolicy(PolicyIdentity p, Budget b) {
        b.records(1); b.string(p.consumer().value()); b.string(p.name()); b.string(p.version());
    }
    default void charge(Budget b) {
        b.records(2); b.string(id().value()); b.location(location());
        switch (this) {
            case Construct c -> {
                b.string(c.kind().contractId()); b.string(c.role()); b.string(c.stage().name()); b.records(1);
                if (c.outcome() instanceof Classified o) {
                    b.string(o.disposition().name()); o.exclusion().ifPresent(r -> b.string(r.name()));
                }
                proofs(c.outcome()).forEach(p -> p.charge(b));
            }
            case Integrity i -> {
                b.links(1); b.string(i.diagnostic().value()); i.observation().ifPresent(s -> chargeSemantic(s,b));
            }
            case Stage s -> {
                b.string(s.stage().name()); b.records(1);
                switch (s.detail()) {
                    case StageProof p -> p.proof().charge(b);
                    case PopulationProof p -> { b.string(p.kind().contractId()); p.proof().charge(b); }
                    case DiagnosticObservation d -> { b.links(d.diagnostics().size()); b.sort(d.diagnostics().size()); d.diagnostics().forEach(x -> b.string(x.value())); }
                    case StageUnavailable u -> b.string(u.reason().name());
                }
            }
            case Identity i -> { b.links(1); b.string(i.expected().value()); b.string(i.field().name()); }
            case Policy p -> {
                chargePolicy(p.policy(),b); b.string(p.requirement().value()); p.exclusion().ifPresent(r -> b.string(r.name()));
            }
        }
    }
}
