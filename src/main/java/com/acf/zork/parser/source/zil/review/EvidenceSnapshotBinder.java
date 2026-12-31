package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import java.security.*;
import java.util.*;

/** Internal v1 decision-metadata fingerprint. No source text or artifact
 * serialization. A fingerprint is not authentication of an upstream producer.
 * The evaluator and gate independently consume trusted in-process inputs. */
public final class EvidenceSnapshotBinder {
    private EvidenceSnapshotBinder() {}

    /** Compute a digest for current input, excluding supplied digest claims.
     * A caller must still independently specify the expected identities. */
    public static Sha256Digest fingerprint(ReviewAggregationInput input) {
        var report = new ReviewFindingAggregator().aggregate(input);
        if (report.execution() != EvaluationExecutionStatus.COMPLETE)
            throw new IllegalArgumentException("Cannot fingerprint an unfinished review");
        return fingerprint(report, new EvaluationBudget(EligibilityEvaluationLimits.DEFAULT));
    }

    static Sha256Digest fingerprint(ReviewReport report, EvaluationBudget budget) {
        var encoder = new Encoder(budget);
        encoder.field("eligibility-evidence-v1");
        encoder.origin(report.observed());
        encoder.field(report.upstreamCoverage().map(c -> c.execution().name()).orElse("absent"));
        encoder.field(report.upstreamCoverage().map(c -> c.coverage().name()).orElse("absent"));
        // Identity anchors express caller claims and include the digest itself.
        // They are independently compared by the evaluator, never hashed here.
        for (var anchor : report.evidence()) {
            budget.visit();
            if (anchor instanceof EvidenceAnchor.Identity) continue;
            encoder.field(anchor.id().value());
            encoder.origin(anchor.snapshot());
            switch (anchor) {
                case EvidenceAnchor.Construct c -> {
                    encoder.field("construct");
                    encoder.field(ReviewKeys.obligation(c.obligation()));
                    if (c.outcome().isEmpty()) encoder.field("absent");
                    else {
                        var outcome = c.outcome().orElseThrow();
                        if (outcome instanceof ObligationOutcome.Classified classified) {
                            encoder.field(classified.disposition().name());
                            encoder.field(classified.exclusion().map(Enum::name).orElse(""));
                        } else encoder.field("gap");
                        encoder.field(Integer.toString(outcome.evidence().size()));
                        for (var e : outcome.evidence()) encoder.evidence(e);
                    }
                }
                case EvidenceAnchor.Integrity i -> {
                    encoder.field("integrity"); encoder.diagnostic(i.diagnostic());
                }
                case EvidenceAnchor.Stage s -> {
                    encoder.field("stage"); encoder.field(s.observation().stage().name());
                    switch (s.observation()) {
                        case EvidenceAnchor.StageObservation.Proof p -> encoder.evidence(p.evidence());
                        case EvidenceAnchor.StageObservation.Population p -> {
                            encoder.field(p.proof().kind().contractId());
                            encoder.field(Long.toString(p.proof().accountedCount()));
                            encoder.evidence(p.proof().evidence());
                        }
                        case EvidenceAnchor.StageObservation.DiagnosticFinding d -> encoder.diagnostic(d.diagnostic());
                        case EvidenceAnchor.StageObservation.DiagnosticAlternatives d -> {
                            encoder.field(Integer.toString(d.diagnostics().size()));
                            for (var diagnostic : d.diagnostics()) encoder.diagnostic(diagnostic);
                        }
                        case EvidenceAnchor.StageObservation.Unavailable u -> {
                            encoder.field(u.reason().name()); encoder.field(u.sourcePath().map(p -> p.value()).orElse(""));
                        }
                        case EvidenceAnchor.StageObservation.VerificationFailure f -> {
                            encoder.field(f.failure().code().name()); encoder.field(f.failure().path().map(p -> p.value()).orElse(""));
                        }
                    }
                }
                case EvidenceAnchor.Policy ignored -> throw new IllegalArgumentException("Unexpected policy evidence");
                case EvidenceAnchor.Identity ignored -> throw new AssertionError();
            }
        }
        return new Sha256Digest(HexFormat.of().formatHex(encoder.digest.digest()));
    }

    private static final class Encoder {
        private final EvaluationBudget budget;
        private final MessageDigest digest;
        private final Map<EvidenceSnapshot, String> origins = new IdentityHashMap<>();
        Encoder(EvaluationBudget budget) {
            this.budget = budget;
            try { digest = MessageDigest.getInstance("SHA-256"); }
            catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        }
        void field(String value) {
            budget.work(1L + value.length());
            int n = value.length();
            for (int shift = 24; shift >= 0; shift -= 8) digest.update((byte)(n >>> shift));
            for (int i = 0; i < n; i++) {
                char c = value.charAt(i); digest.update((byte)(c >>> 8)); digest.update((byte)c);
            }
        }
        void origin(EvidenceSnapshot snapshot) {
            field(origins.computeIfAbsent(snapshot, s -> {
                s.scope().ifPresent(scope -> {
                    for (var f : scope.manifest().files()) { budget.visit(); budget.work(100L + f.path().value().length()); }
                    for (var p : scope.reachableDocuments()) { budget.visit(); budget.work(p.value().length()); }
                    for (var p : scope.unreferencedDocuments().orElse(List.of())) { budget.visit(); budget.work(p.value().length()); }
                    for (var p : scope.unavailableRequiredDocuments()) { budget.visit(); budget.work(p.value().length()); }
                });
                s.source().ifPresent(source -> {
                    budget.work(source.sourceRevision().repository().length() + source.entryPath().value().length());
                    source.buildOptions().definitions().forEach((k,v) -> budget.work(1L + k.length() + v.length()));
                });
                s.importer().ifPresent(tool -> budget.work(1L + tool.name().length() + tool.version().length() + tool.implementationRevision().value().length()));
                s.profile().ifPresent(profile -> budget.work(1L + profile.name().length() + profile.version().length()));
                return ReviewKeys.origin(s);
            }));
        }
        void evidence(CoverageEvidence e) {
            budget.visit();
            field(e.stage().name()); field(e.ruleId()); field(e.context());
            switch (e.location()) {
                case CoverageLocation.SourceOccurrenceLocation occurrence -> {
                    field("occurrence"); provenance(occurrence.provenance());
                }
                case CoverageLocation.PrerequisiteLocation prerequisite -> {
                    field("prerequisite"); field(prerequisite.stage().name());
                    field(prerequisite.sourcePath().map(p -> p.value()).orElse(""));
                }
            }
            field(e.declaration().isPresent() ? "declaration" : "no-declaration");
            e.declaration().ifPresent(d -> provenance(d.provenance()));
            // Rationale/diagnostic wording and semantic payload values are not
            // predicates of this policy; bind their typed occurrence identity.
            field(e.semanticEvidence().map(a -> a.getClass().getSimpleName()).orElse(""));
            e.semanticEvidence().ifPresent(a -> {
                provenance(a.provenance());
                if (a instanceof SemanticEvidence.Expression expression) field(expression.value().kind().name());
                if (a instanceof SemanticEvidence.Declaration declaration) {
                    field(declaration.value().kind().name());
                    field(declaration.value().context().name());
                }
                if (a instanceof SemanticEvidence.AnalyzedReference reference)
                    field(reference.value().resolution().getClass().getSimpleName());
            });
            field(Integer.toString(e.diagnostics().size()));
            for (var d : e.diagnostics()) diagnostic(d);
        }
        void provenance(com.acf.zork.parser.source.zil.semantic.SourceProvenance provenance) {
            field(ReviewKeys.span(provenance.span()));
            field(Integer.toString(provenance.expressionIndex()));
        }
        void diagnostic(SourceDiagnostic d) {
            budget.visit();
            if (d instanceof com.acf.zork.parser.source.zil.include.IncludeDiagnostic include)
                include.cycle().ifPresent(c -> { for (var o : c.occurrences()) { budget.visit(); budget.work(1L + o.targetPath().value().length()); } });
            field(ReviewKeys.diagnostic(d)); field(d.severity().name());
        }
    }
}
