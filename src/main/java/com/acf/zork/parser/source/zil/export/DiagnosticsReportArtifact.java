package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.review.*;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Immutable description of potentially conflicting observations, not an evaluator. */
public final class DiagnosticsReportArtifact implements Artifact {
    private record DecisionKey(ArtifactOriginId expected, ArtifactOriginId observed, Optional<PolicyIdentity> requested) {}
    private final ArtifactHeader header;
    private final List<ArtifactDiagnostic> diagnostics;
    private final List<ArtifactEvidence> evidence;
    private final List<ArtifactFinding> findings;
    private final List<ArtifactDecision> decisions;

    private DiagnosticsReportArtifact(ArtifactHeader header, List<ArtifactDiagnostic> diagnostics,
                                      List<ArtifactEvidence> evidence, List<ArtifactFinding> findings,
                                      List<ArtifactDecision> decisions) {
        this.header = header; this.diagnostics = diagnostics; this.evidence = evidence;
        this.findings = findings; this.decisions = decisions;
    }
    public static DiagnosticsReportArtifact of(ArtifactHeader header, List<ArtifactDiagnostic> diagnostics,
                                               List<ArtifactEvidence> evidence, List<ArtifactFinding> findings,
                                               List<ArtifactDecision> decisions) {
        return of(header,diagnostics,evidence,findings,decisions,ArtifactModelLimits.DEFAULT);
    }
    public static DiagnosticsReportArtifact of(ArtifactHeader header, List<ArtifactDiagnostic> diagnostics,
                                               List<ArtifactEvidence> evidence, List<ArtifactFinding> findings,
                                               List<ArtifactDecision> decisions, ArtifactModelLimits limits) {
        var b = new Budget(limits);
        var origins = Objects.requireNonNull(header).validate(ArtifactKind.DIAGNOSTICS_REPORT,b);
        b.records((long)diagnostics.size()+evidence.size()+findings.size()+decisions.size());
        b.sort(diagnostics.size()); b.sort(evidence.size()); b.sort(findings.size()); b.sort(decisions.size());
        var locationOrders = new HashMap<ArtifactOriginId,Comparator<ArtifactLocation>>();
        origins.forEach((id,o) -> locationOrders.put(id, ArtifactHeader.locationOrder(o)));
        // Validate referenced origin before invoking canonical ordering.
        for (var d : diagnostics) { ArtifactHeader.origin(origins,d.origin(),b); d.charge(b); }
        for (var e : evidence) { ArtifactHeader.origin(origins,e.origin(),b); e.charge(b); }
        var ds = sortedUnique(diagnostics, ArtifactDiagnostic::id,
                Comparator.comparing(ArtifactDiagnostic::origin)
                        .thenComparing((a,c) -> locationOrders.get(a.origin()).compare(a.location(),c.location()))
                        .thenComparing(d -> d.detail().stage().name()).thenComparing(d -> d.detail().code())
                        .thenComparingInt(ArtifactDiagnostic::multiplicity).thenComparing(ArtifactDiagnostic::id));
        var es = sortedUnique(evidence, ArtifactEvidence::id, Comparator.comparing(ArtifactEvidence::origin)
                .thenComparing((a,c) -> locationOrders.get(a.origin()).compare(a.location(),c.location()))
                .thenComparing(ArtifactEvidence::id));
        var di = index(ds, ArtifactDiagnostic::id); var ei = index(es, ArtifactEvidence::id);
        var groupCounts = new HashMap<ArtifactDiagnostic.Group,Integer>();
        for (var d : ds) groupCounts.merge(d.group(),1,Integer::sum);
        for (var d : ds) require(d.multiplicity() < groupCounts.get(d.group()),
                "Diagnostic multiplicity must be a contiguous zero-based population");
        for (var e : es) validateEvidence(e,origins,di,b);
        var ranks = new HashMap<EvidenceId,Integer>(); es.forEach(e -> ranks.put(e.id(),ranks.size()));
        for (var f : findings) {
            require(ranks.containsKey(f.primaryEvidence()), "Unknown primary evidence");
            require(ei.keySet().containsAll(f.evidence()), "Finding has unknown evidence");
            b.string(f.id().value()); b.string(f.kind().name()); b.links(1L + f.evidence().size());
            b.string(f.primaryEvidence().value()); b.sort(f.evidence().size()); f.evidence().forEach(e -> b.string(e.value()));
        }
        var fs = sortedUnique(findings, ArtifactFinding::id, Comparator.comparingInt((ArtifactFinding f) -> ranks.get(f.primaryEvidence()))
                .thenComparing(ArtifactFinding::id));
        var fi = index(fs,ArtifactFinding::id);
        var cs = sortedUnique(decisions, d -> new DecisionKey(d.expected(),d.observed(),d.requestedPolicy()),
                Comparator.comparing(ArtifactDecision::expected).thenComparing(ArtifactDecision::observed)
                        .thenComparing(d -> d.requestedPolicy().map(p -> p.consumer().value()).orElse(""))
                        .thenComparing(d -> d.requestedPolicy().map(PolicyIdentity::name).orElse(""))
                        .thenComparing(d -> d.requestedPolicy().map(PolicyIdentity::version).orElse("")));
        for (var d : cs) {
            d.charge(b);
            ArtifactHeader.origin(origins,d.expected(),b); var observed = ArtifactHeader.origin(origins,d.observed(),b);
            validateDecision(d, observed, ei,fi,origins,di,b);
        }
        return new DiagnosticsReportArtifact(header,ds,es,fs,cs);
    }
    private static ArtifactDiagnostic diagnostic(Map<ArtifactDiagnosticId,ArtifactDiagnostic> diagnostics,
                                                  ArtifactDiagnosticId id, ArtifactOriginId origin) {
        var d = diagnostics.get(id);
        require(d != null && d.origin().equals(origin), "Diagnostic link must resolve in its own origin");
        return d;
    }
    private static void proof(ArtifactEvidence.Proof proof, ArtifactOriginId origin,
                              Map<ArtifactDiagnosticId,ArtifactDiagnostic> diagnostics) {
        proof.diagnostics().forEach(id -> diagnostic(diagnostics,id,origin));
    }
    private static boolean sameLocation(ArtifactLocation a, ArtifactLocation b) {
        if (a instanceof ArtifactLocation.SpanLocation x && b instanceof ArtifactLocation.SpanLocation y)
            return x.span().equals(y.span());
        return a.equals(b);
    }
    private static void validateEvidence(ArtifactEvidence e, Map<ArtifactOriginId,ArtifactOrigin> origins,
                                         Map<ArtifactDiagnosticId,ArtifactDiagnostic> diagnostics, Budget b) {
        switch (e) {
            case ArtifactEvidence.Construct c -> ArtifactEvidence.proofs(c.outcome()).forEach(p -> proof(p,c.origin(),diagnostics));
            case ArtifactEvidence.Integrity i -> {
                var d = diagnostic(diagnostics,i.diagnostic(),i.origin());
                require(d.detail() instanceof ArtifactDiagnostic.Semantic && sameLocation(d.location(),i.location()),
                        "Integrity evidence must refer to matching semantic diagnostic");
            }
            case ArtifactEvidence.Stage s -> {
                switch (s.detail()) {
                    case ArtifactEvidence.StageProof p -> proof(p.proof(),s.origin(),diagnostics);
                    case ArtifactEvidence.PopulationProof p -> proof(p.proof(),s.origin(),diagnostics);
                    case ArtifactEvidence.DiagnosticObservation d -> {
                        ArtifactDiagnostic.Group group = null;
                        for (var id : d.diagnostics()) {
                            var value = diagnostic(diagnostics,id,s.origin());
                            require(value.detail().stage() == s.stage() && sameLocation(value.location(),s.location()),
                                    "Stage diagnostic observation mismatch");
                            if (group == null) group = value.group();
                            else require(group.equals(value.group()), "Alternatives must identify same projected typed diagnostic");
                        }
                    }
                    case ArtifactEvidence.StageUnavailable ignored -> { }
                }
            }
            case ArtifactEvidence.Identity i -> ArtifactHeader.origin(origins,i.expected(),b);
            case ArtifactEvidence.Policy ignored -> { }
        }
    }
    private static void validateDecision(ArtifactDecision d, ArtifactOrigin observed, Map<EvidenceId,ArtifactEvidence> evidence,
                                         Map<FindingId,ArtifactFinding> findings, Map<ArtifactOriginId,ArtifactOrigin> origins,
                                         Map<ArtifactDiagnosticId,ArtifactDiagnostic> diagnostics, Budget b) {
        var reviewEvidence = new HashSet<>(d.reviewEvidence());
        var reviewFindings = new HashSet<>(d.reviewFindings());
        require(evidence.keySet().containsAll(reviewEvidence) && findings.keySet().containsAll(reviewFindings),
                "Decision references unknown review observation");
        for (var f : reviewFindings) {
            b.work(findings.get(f).evidence().size());
            require(reviewEvidence.containsAll(findings.get(f).evidence()), "Decision omits its finding evidence");
        }
        var outcomeEvidence = new HashMap<RequirementId,Set<EvidenceId>>();
        for (var o : d.outcomes()) {
            var ids = new HashSet<>(o.evidence()); outcomeEvidence.put(o.requirement(),ids);
            require(reviewEvidence.containsAll(ids), "Outcome refers outside its review");
            if (o.disposition() == RequirementDisposition.SATISFIED) require(ids.stream().map(evidence::get)
                    .anyMatch(e -> positiveRepresentation(e,origins)), "Satisfied condition lacks positive non-policy evidence");
            if (o.disposition() == RequirementDisposition.NOT_APPLICABLE) {
                var condition = StrictStaticReferencePolicy.POLICY.requirements().stream()
                        .filter(r -> r.id().equals(o.requirement())).findFirst().orElseThrow().condition();
                require(condition instanceof RequirementCondition.Capability capability
                        && ids.stream().map(evidence::get).anyMatch(e ->
                        e instanceof ArtifactEvidence.Construct c && c.kind() == capability.kind()
                                && c.outcome() instanceof ArtifactEvidence.Classified classified && classified.exclusion().equals(o.exclusion())
                        || e instanceof ArtifactEvidence.Stage s && s.detail() instanceof ArtifactEvidence.PopulationProof p
                                && p.kind() == capability.kind()), "Exclusion lacks matching construct or population evidence");
            }
            for (var id : ids) if (evidence.get(id) instanceof ArtifactEvidence.Policy p)
                require(d.recognizedPolicy().filter(p.policy()::equals).isPresent()
                        && p.requirement().equals(o.requirement()), "Outcome references another policy or requirement");
        }
        for (var effect : d.effects()) {
            var outcome = outcomeEvidence.get(effect.requirement());
            var finding = findings.get(effect.finding());
            require(outcome != null && finding != null && reviewFindings.contains(effect.finding())
                    && outcome.containsAll(effect.evidence()), "Effect must resolve within decision");
            b.work(finding.evidence().size());
            var supporting = new HashSet<>(finding.evidence());
            require(effect.evidence().stream().anyMatch(supporting::contains), "Effect lacks original finding evidence");
        }
        if (d.eligibility() == EligibilityStatus.ELIGIBLE) {
            require(observed.fullyIdentified(), "Positive decision requires fully identified origin");
            for (var id : reviewFindings) require(switch (findings.get(id).kind()) {
                case DUPLICATE_DECLARATION, UNRESOLVED_REFERENCE, AMBIGUOUS_REFERENCE, CONTRADICTORY_EVIDENCE,
                        IDENTITY_MISMATCH, RESOURCE_EXHAUSTION, MISSING_EVIDENCE, UNSUPPORTED_CAPABILITY,
                        UNCLASSIFIED_CONSTRUCT, UNKNOWN_APPLICABILITY -> false;
                default -> true;
            }, "Positive decision contains contradictory review finding");
            for (var id : reviewEvidence) {
                var e = evidence.get(id);
                require(e.origin().equals(d.observed()), "Positive decision contains incompatible evidence origin");
                if (e instanceof ArtifactEvidence.Identity i) require(i.expected().equals(d.expected()) && positiveRepresentation(i,origins),
                        "Positive decision contains contradictory identity evidence");
                if (e instanceof ArtifactEvidence.Policy p)
                    require(d.recognizedPolicy().filter(p.policy()::equals).isPresent(), "Positive decision contains different policy evidence");
                if (e instanceof ArtifactEvidence.Construct c) require(positiveRepresentation(c,origins),
                        "Positive decision contains pending, unsupported or gapped construct");
                if (e instanceof ArtifactEvidence.Stage s) {
                    require(!(s.detail() instanceof ArtifactEvidence.StageUnavailable), "Positive decision contains unavailable stage");
                    if (s.detail() instanceof ArtifactEvidence.DiagnosticObservation o)
                        for (var diagnostic : o.diagnostics()) require(!negativeDiagnostic(diagnostics.get(diagnostic)),
                                "Positive decision contains error or failed verification");
                }
                if (e instanceof ArtifactEvidence.Integrity i) require(!negativeDiagnostic(diagnostics.get(i.diagnostic())),
                        "Positive decision contains integrity error");
            }
        }
    }
    private static boolean positiveRepresentation(ArtifactEvidence e, Map<ArtifactOriginId,ArtifactOrigin> origins) {
        return switch (e) {
            case ArtifactEvidence.Construct c -> c.outcome() instanceof ArtifactEvidence.Classified o
                    && (o.disposition() == ConstructDisposition.SUPPORTED || o.disposition() == ConstructDisposition.OUT_OF_SCOPE
                    || o.disposition() == ConstructDisposition.SUPPRESSED);
            case ArtifactEvidence.Stage s -> s.detail() instanceof ArtifactEvidence.StageProof || s.detail() instanceof ArtifactEvidence.PopulationProof;
            case ArtifactEvidence.Identity i -> {
                var a = origins.get(i.expected()); var b = origins.get(i.origin());
                yield switch (i.field()) {
                    case SOURCE -> knownMatch(a.source(),b.source());
                    case IMPORTER -> knownMatch(a.importer(),b.importer());
                    case COVERAGE_PROFILE -> knownMatch(a.coverageProfile(),b.coverageProfile());
                    case EVIDENCE_SCOPE -> knownMatch(a.scope(),b.scope());
                    case EVIDENCE_DIGEST -> knownMatch(a.evidenceSha256(),b.evidenceSha256());
                };
            }
            case ArtifactEvidence.Integrity ignored -> false;
            case ArtifactEvidence.Policy ignored -> false;
        };
    }
    private static boolean negativeDiagnostic(ArtifactDiagnostic d) {
        return d.detail() instanceof ArtifactDiagnostic.Verification
                || d.detail() instanceof ArtifactDiagnostic.Semantic s && switch (s.type()) {
                    case DUPLICATE_DECLARATION, UNRESOLVED_REFERENCE, AMBIGUOUS_REFERENCE -> true;
                    default -> false;
                }
                || d.detail().severity().filter(DiagnosticSeverity.ERROR::equals).isPresent();
    }
    private static boolean knownMatch(Optional<?> a, Optional<?> b) { return a.isPresent() && a.equals(b); }
    @Override public ArtifactHeader header() { return header; }
    public List<ArtifactDiagnostic> diagnostics() { return diagnostics; }
    public List<ArtifactEvidence> evidence() { return evidence; }
    public List<ArtifactFinding> findings() { return findings; }
    public List<ArtifactDecision> decisions() { return decisions; }
    @Override public boolean equals(Object other) {
        return other instanceof DiagnosticsReportArtifact a && header.equals(a.header) && diagnostics.equals(a.diagnostics)
                && evidence.equals(a.evidence) && findings.equals(a.findings) && decisions.equals(a.decisions);
    }
    @Override public int hashCode() { return Objects.hash(header,diagnostics,evidence,findings,decisions); }
}
