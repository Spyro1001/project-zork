package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.zil.completeness.*;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.BlockingReason.*;
import static com.acf.zork.parser.source.zil.review.RequirementDisposition.*;

/** Evaluate only the fixed reference contract against original trusted producer
 * results. No policy injection, caller findings, source reads or publication. */
public final class EligibilityEvaluator {
    public EligibilityResult evaluate(PolicyIdentity policy, ReviewAggregationInput input) {
        return evaluate(Optional.ofNullable(policy), input, EligibilityEvaluationLimits.DEFAULT);
    }

    public EligibilityResult evaluate(Optional<PolicyIdentity> requested, ReviewAggregationInput input,
                                      EligibilityEvaluationLimits limits) {
        Objects.requireNonNull(requested); Objects.requireNonNull(input); Objects.requireNonNull(limits);
        var review = new ReviewFindingAggregator().aggregate(input);
        var session = new Session(requested, input.context(), review, limits);
        return session.run();
    }

    private static final class Session {
        final Optional<PolicyIdentity> requested;
        final EligibilityContext context;
        final ReviewReport review;
        final EvaluationBudget budget;
        final List<RequirementOutcome> outcomes = new ArrayList<>();
        final List<RequirementEffect> effects = new ArrayList<>();
        final EnumSet<BlockingReason> reasons = EnumSet.noneOf(BlockingReason.class);
        final Map<EvidenceId, EvidenceAnchor> anchors = new HashMap<>();
        final Map<CoverageObligationKind, List<EvidenceAnchor.Construct>> categories = new EnumMap<>(CoverageObligationKind.class);
        final Map<CoverageObligationKind, List<EvidenceAnchor.Stage>> proofs = new EnumMap<>(CoverageObligationKind.class);
        final List<EvidenceAnchor.Identity> identities = new ArrayList<>();
        final List<EvidenceAnchor.Stage> stages = new ArrayList<>();
        ProcessingAccounting.Limit exhausted;
        boolean digestMatches;
        com.acf.zork.parser.source.zil.manifest.Sha256Digest computedDigest;
        Session(Optional<PolicyIdentity> requested, EligibilityContext context, ReviewReport review, EligibilityEvaluationLimits limits) {
            this.requested = requested; this.context = context; this.review = review; this.budget = new EvaluationBudget(limits);
        }

        EligibilityResult run() {
            boolean known = requested.filter(StrictStaticReferencePolicy.ID::equals).isPresent();
            var policy = known ? Optional.of(StrictStaticReferencePolicy.POLICY) : Optional.<ConsumerPolicy>empty();
            var pending = new TreeSet<RequirementId>();
            policy.ifPresent(p -> p.requirements().forEach(r -> pending.add(r.id())));
            var execution = EvaluationExecutionStatus.COMPLETE;
            if (!known) reasons.add(UNKNOWN_POLICY);
            if (!review.exhaustive()) reasons.add(INCOMPLETE_POPULATION);
            if (review.accounting().exhaustedLimit().isPresent()) reasons.add(RESOURCE_EXHAUSTION);
            if (known) {
                try {
                    for (var a : review.evidence()) {
                        budget.visit(); anchors.put(a.id(), a);
                        if (a instanceof EvidenceAnchor.Construct c) {
                            categories.computeIfAbsent(c.obligation().kind(), k -> new ArrayList<>()).add(c);
                        } else if (a instanceof EvidenceAnchor.Identity i) identities.add(i);
                        else if (a instanceof EvidenceAnchor.Stage s) {
                            stages.add(s);
                            if (s.observation() instanceof EvidenceAnchor.StageObservation.Population p)
                                proofs.computeIfAbsent(p.proof().kind(), k -> new ArrayList<>()).add(s);
                        }
                    }
                    if (review.execution() == EvaluationExecutionStatus.COMPLETE) {
                        computedDigest = EvidenceSnapshotBinder.fingerprint(review, budget);
                        digestMatches = context.expected().evidenceDigest().filter(computedDigest::equals).isPresent()
                                && context.observed().evidenceDigest().filter(computedDigest::equals).isPresent();
                    }
                    for (var requirement : policy.orElseThrow().requirements()) {
                        budget.requirement();
                        var answer = evaluate(requirement);
                        // Atomic admission: if an effect cannot be retained the requirement remains pending.
                        var links = new ArrayList<RequirementEffect>();
                        var evidence = new TreeSet<>(answer.evidence());
                        for (var finding : review.findings()) {
                            budget.visit();
                            if (!affects(requirement.condition(), finding)) continue;
                            budget.effect();
                            budget.work(finding.evidence().size());
                            evidence.addAll(finding.evidence());
                            links.add(new RequirementEffect(requirement.id(), finding.id(), finding.evidence(),
                                    "Typed finding affects " + requirement.id().value()));
                        }
                        budget.work(evidence.size() + (long) links.size());
                        var outcome = new RequirementOutcome(requirement.id(), answer.disposition(), List.copyOf(evidence),
                                Optional.ofNullable(answer.exclusion()), Optional.ofNullable(answer.reason()), answer.rationale());
                        outcomes.add(outcome); effects.addAll(links); pending.remove(requirement.id());
                        outcome.blockingReason().ifPresent(reasons::add);
                    }
                } catch (EvaluationBudget.Exhausted e) {
                    exhausted = e.limit; reasons.add(RESOURCE_EXHAUSTION);
                    reasons.add(INCOMPLETE_EVALUATION); execution = EvaluationExecutionStatus.INCOMPLETE;
                } catch (IllegalArgumentException | IllegalStateException e) {
                    // Preserve already committed requirements; an inconsistent internal
                    // evaluation cannot be reported as success or certify pending slots.
                    reasons.add(FAILED_EVALUATION); execution = EvaluationExecutionStatus.FAILED;
                }
            }
            if (review.execution() == EvaluationExecutionStatus.FAILED) reasons.add(FAILED_STAGE);
            if (review.execution() == EvaluationExecutionStatus.INCOMPLETE) reasons.add(INCOMPLETE_STAGE);
            boolean eligible = reasons.isEmpty() && known && pending.isEmpty()
                    && review.upstreamCoverage().filter(UpstreamCoverage::complete).isPresent()
                    && execution == EvaluationExecutionStatus.COMPLETE && context.fullyMatching() && digestMatches;
            if (!eligible && reasons.isEmpty()) reasons.add(INCOMPLETE_POPULATION);
            return new EligibilityResult(requested, policy, context, review, execution,
                    eligible ? EligibilityStatus.ELIGIBLE : EligibilityStatus.BLOCKED, outcomes, effects,
                    new RequirementAccounting(known, List.copyOf(pending), budget.accounting(exhausted)),
                    List.copyOf(reasons), eligible ? "All fixed reference requirements positively established"
                    : "Strict reference eligibility not established");
        }

        Answer evaluate(EligibilityRequirement requirement) {
            return switch (requirement.condition()) {
                case RequirementCondition.Stage s -> stage(s.stage());
                case RequirementCondition.Capability c -> capability(c.kind(), requirement.allowedExclusions());
                case RequirementCondition.Integrity i -> integrity(i.kind());
                case RequirementCondition.Prerequisite p -> switch (p) {
                    case MATCHING_IDENTITIES -> identity();
                    case EXHAUSTIVE_COVERAGE -> coverage();
                };
            };
        }

        Answer identity() {
            var evidence = new TreeSet<EvidenceId>();
            for (var i : identities) { budget.visit(); evidence.add(i.id()); }
            if (!context.expected().fullyIdentified() || !context.observed().fullyIdentified())
                return unknown(MISSING_EVIDENCE, evidence, "Complete identity and digest claims required");
            if (!context.fullyMatching() || !digestMatches)
                return unknown(IDENTITY_MISMATCH, evidence, "Claims differ or do not match computed fingerprint: "
                        + (computedDigest == null ? "unavailable" : computedDigest.value()));
            for (var i : identities) {
                budget.visit();
                if (!i.fieldMatches()) return unknown(IDENTITY_MISMATCH, evidence, "Producer identity differs");
            }
            if (evidence.isEmpty()) return unknown(MISSING_EVIDENCE, evidence, "No original identity comparison");
            return yes(evidence, "Current typed evidence fingerprint and identity claims match: " + computedDigest.value());
        }

        Answer stage(AnalysisStage stage) {
            var slots = switch (stage) {
                case SOURCE_IDENTITY -> List.of("source-identity");
                case LEXICAL -> List.of("lexical-evidence");
                case STRUCTURAL -> List.of("structural-evidence");
                case DEPENDENCY -> List.of("dependency-population");
                case STATIC_SEMANTIC -> List.of("static-semantic-evidence");
                case COMPLETENESS -> List.of("recognition-evidence", "assessment-evidence");
            };
            var ids = new TreeSet<EvidenceId>();
            var accepted = new HashSet<String>();
            boolean contradiction = false, failed = false, incomplete = false;
            for (var c : categories.getOrDefault(CoverageObligationKind.PREREQUISITE_EVIDENCE, List.of())) {
                budget.visit();
                if (!(c.obligation().location() instanceof CoverageLocation.PrerequisiteLocation p)
                        || p.stage() != stage || p.sourcePath().isPresent() || !slots.contains(c.obligation().role())) continue;
                ids.add(c.id());
                if (c.snapshot().equals(context.observed()) &&
                        c.outcome().orElse(null) instanceof ObligationOutcome.Classified outcome &&
                        outcome.disposition() == ConstructDisposition.SUPPORTED && positiveRule(c, outcome)) {
                    if (!accepted.add(c.obligation().role())) contradiction = true;
                } else incomplete = true;
            }
            for (var s : stages) {
                budget.visit();
                if (s.observation().stage() != stage) continue;
                if (s.observation() instanceof EvidenceAnchor.StageObservation.Unavailable u) {
                    ids.add(s.id());
                    if (u.reason() == CONTRADICTORY_EVIDENCE) contradiction = true;
                    else if (u.reason() == FAILED_STAGE) failed = true;
                    else incomplete = true;
                } else if (s.observation() instanceof EvidenceAnchor.StageObservation.VerificationFailure
                        || s.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticFinding d
                        && d.diagnostic().severity() == DiagnosticSeverity.ERROR
                        || s.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticAlternatives d
                        && errorAlternative(d)) {
                    ids.add(s.id()); failed = true;
                }
            }
            if (contradiction || failed && !accepted.isEmpty()) return unknown(CONTRADICTORY_EVIDENCE, ids, "Contrary stage evidence");
            if (failed) return no(FAILED_STAGE, ids, "Required stage failed");
            if (incomplete || accepted.size() != slots.size()) return unknown(MISSING_EVIDENCE, ids, "Exact accepted prerequisite slots not established");
            return yes(ids, "Every exact prerequisite slot accepted");
        }

        boolean positiveRule(EvidenceAnchor.Construct c, ObligationOutcome.Classified outcome) {
            boolean match = false;
            for (var e : outcome.evidence()) {
                budget.visit();
                if (e.location().equals(c.obligation().location())
                        && e.ruleId().equals(c.obligation().kind().contractId() + "." + c.obligation().role())
                        && (c.obligation().kind() != CoverageObligationKind.PREREQUISITE_EVIDENCE
                            || c.obligation().location() instanceof CoverageLocation.PrerequisiteLocation p
                            && p.stage() == e.stage() && e.context().equals("PREREQUISITE"))) match = true;
            }
            return match;
        }

        Answer capability(CoverageObligationKind kind, List<ExclusionRule> allowed) {
            var ids = new TreeSet<EvidenceId>();
            var seen = new HashSet<CoverageObligationId>();
            boolean missing = false, contrary = false, unsupported = false, unknown = false;
            boolean allExcluded = true;
            var exclusions = EnumSet.noneOf(ExclusionRule.class);
            var population = proofs.getOrDefault(kind, List.of());
            long count = -1;
            for (var p : population) {
                budget.visit(); ids.add(p.id());
                var proof = ((EvidenceAnchor.StageObservation.Population)p.observation()).proof();
                if (p.snapshot().equals(context.observed())
                        && proof.evidence().stage() == AnalysisStage.COMPLETENESS
                        && proof.evidence().ruleId().equals("inventory." + kind.contractId())
                        && proof.evidence().context().equals("EXHAUSTIVE_CATEGORY")) count = proof.accountedCount();
                else contrary = true;
            }
            for (var c : categories.getOrDefault(kind, List.of())) {
                budget.visit(); ids.add(c.id());
                if (!seen.add(c.obligation()) || !c.snapshot().equals(context.observed())) contrary = true;
                if (!(c.outcome().orElse(null) instanceof ObligationOutcome.Classified outcome)
                        || !positiveRule(c, outcome)) { missing = true; continue; }
                switch (outcome.disposition()) {
                    case SUPPORTED -> allExcluded = false;
                    case OUT_OF_SCOPE, SUPPRESSED -> {
                        if (outcome.exclusion().filter(allowed::contains).isEmpty()
                                || !validExclusion(c, outcome)) unknown = true;
                        else exclusions.add(outcome.exclusion().orElseThrow());
                    }
                    case RECOGNIZED_UNSUPPORTED -> unsupported = true;
                    case UNCLASSIFIED -> unknown = true;
                }
            }
            if (contrary || population.size() > 1) return unknown(CONTRADICTORY_EVIDENCE, ids, "Conflicting category evidence");
            if (unsupported) return no(UNSUPPORTED_CAPABILITY, ids, "Required capability unsupported");
            if (unknown) return unknown(UNKNOWN_APPLICABILITY, ids, "Unclassified or unjustifiably excluded obligation");
            if (missing || count < 0 || count != seen.size() || !review.exhaustive())
                return unknown(INCOMPLETE_POPULATION, ids, "Category population not exhaustively reconciled");
            if (allExcluded && !seen.isEmpty() && exclusions.size() == 1)
                return new Answer(NOT_APPLICABLE, null, exclusions.iterator().next(), ids,
                        "Exhaustive nonempty category uniformly excluded by its declared rule");
            return yes(ids, "All category obligations accounted for, including established exclusions or empty population");
        }

        boolean validExclusion(EvidenceAnchor.Construct c, ObligationOutcome.Classified outcome) {
            var rule = outcome.exclusion().orElseThrow();
            var role = c.obligation().role();
            var kind = c.obligation().kind();
            // Approved producer-specific role/rule pairs; never exclude other
            // occurrences merely because a surrounding context is inert.
            return switch (kind) {
                case ACTIVE_TOP_LEVEL_FORM -> role.equals("form-role") && rule == ExclusionRule.ESTABLISHED_INERT_CONTEXT;
                case DECLARATION_KIND_AND_CONTEXT -> role.equals("behavior-evaluation")
                        ? rule == ExclusionRule.BEHAVIORAL_EVALUATION
                        : role.equals("header") && rule != ExclusionRule.BEHAVIORAL_EVALUATION;
                case PROPERTY_VALUE_EXPRESSION -> role.equals("value-evaluation") && rule == ExclusionRule.BEHAVIORAL_EVALUATION;
                case READER_CONSTRUCT -> switch (role) {
                    case "value-evaluation", "type-evaluation" -> rule == ExclusionRule.BEHAVIORAL_EVALUATION;
                    case "active-interpretation" -> rule == ExclusionRule.ESTABLISHED_READER_SUPPRESSION;
                    case "reader-context" -> rule != ExclusionRule.BEHAVIORAL_EVALUATION;
                    default -> false;
                };
                case UNCLASSIFIED_ACTIVE_CONSTRUCT -> role.equals("residual") && rule != ExclusionRule.BEHAVIORAL_EVALUATION;
                default -> false;
            };
        }

        Answer integrity(RequirementCondition.IntegrityKind kind) {
            var stage = stage(kind == RequirementCondition.IntegrityKind.SOURCE ? AnalysisStage.SOURCE_IDENTITY : AnalysisStage.STATIC_SEMANTIC);
            var ids = new TreeSet<>(stage.evidence());
            boolean defect = false;
            for (var finding : review.findings()) {
                budget.visit();
                if (integrityFinding(kind, finding)) { budget.work(finding.evidence().size()); ids.addAll(finding.evidence()); defect = true; }
            }
            if (kind == RequirementCondition.IntegrityKind.REFERENCE) {
                for (var c : categories.getOrDefault(CoverageObligationKind.SYMBOLIC_REFERENCE, List.of())) {
                    budget.visit();
                    if (!c.snapshot().equals(context.observed()) || c.outcome().isEmpty()) continue;
                    for (var evidence : c.outcome().orElseThrow().evidence()) {
                        budget.visit();
                        if (evidence.semanticEvidence().orElse(null) instanceof SemanticEvidence.AnalyzedReference reference
                                && (reference.value().resolution() instanceof com.acf.zork.parser.source.zil.semantic.UnresolvedReference
                                || reference.value().resolution() instanceof com.acf.zork.parser.source.zil.semantic.AmbiguousReference)) {
                            ids.add(c.id()); defect = true;
                        }
                    }
                }
            }
            if (defect) return no(INTEGRITY_DEFECT, ids, "Independent integrity defect");
            if (kind == RequirementCondition.IntegrityKind.SOURCE) {
                var dependency = stage(AnalysisStage.DEPENDENCY);
                budget.work(dependency.evidence().size()); ids.addAll(dependency.evidence());
                if (dependency.disposition() != SATISFIED)
                    return unknown(MISSING_EVIDENCE, ids, "Accepted dependency evidence required for source integrity");
            }
            if (stage.disposition() != SATISFIED || !review.exhaustive())
                return unknown(MISSING_EVIDENCE, ids, "Accepted integrity population not established");
            var categoryKind = kind == RequirementCondition.IntegrityKind.SOURCE ? CoverageObligationKind.SOURCE_DEPENDENCY
                    : kind == RequirementCondition.IntegrityKind.DECLARATION ? CoverageObligationKind.DECLARATION_KIND_AND_CONTEXT
                    : CoverageObligationKind.SYMBOLIC_REFERENCE;
            var category = capability(categoryKind, StrictStaticReferencePolicy.exclusions(categoryKind));
            budget.work(category.evidence().size()); ids.addAll(category.evidence());
            if (category.disposition() != SATISFIED && category.disposition() != NOT_APPLICABLE) return unknown(MISSING_EVIDENCE, ids, "Integrity population not fully accounted for");
            return yes(ids, "Accepted and reconciled integrity population without applicable defects");
        }

        Answer coverage() {
            var ids = new TreeSet<EvidenceId>();
            boolean gap = false, uncertain = false;
            for (var kind : CoverageObligationKind.values()) {
                var answer = capability(kind, StrictStaticReferencePolicy.exclusions(kind));
                budget.work(answer.evidence().size()); ids.addAll(answer.evidence());
                if (answer.disposition() == UNSATISFIED) gap = true;
                if (answer.disposition() == UNDETERMINED) uncertain = true;
            }
            if (gap || review.upstreamCoverage().filter(c -> c.coverage() == LanguageCoverageStatus.PARTIAL).isPresent()) {
                if (!ids.isEmpty()) return no(COVERAGE_GAP, ids, "Strict reference requires complete language coverage");
            }
            if (uncertain || !review.exhaustive() || review.upstreamCoverage().filter(UpstreamCoverage::complete).isEmpty())
                return unknown(INCOMPLETE_POPULATION, ids, "Exhaustive complete coverage not established");
            return yes(ids, "Original coverage complete and all category populations reconciled");
        }

        boolean errorAlternative(EvidenceAnchor.StageObservation.DiagnosticAlternatives alternatives) {
            boolean error = false;
            for (var diagnostic : alternatives.diagnostics()) {
                budget.visit();
                if (diagnostic.severity() == DiagnosticSeverity.ERROR) error = true;
            }
            return error;
        }

        boolean integrityFinding(RequirementCondition.IntegrityKind kind, ReviewFinding finding) {
            return switch (kind) {
                case DECLARATION -> finding.kind() == ReviewFindingKind.DUPLICATE_DECLARATION;
                case REFERENCE -> finding.kind() == ReviewFindingKind.UNRESOLVED_REFERENCE || finding.kind() == ReviewFindingKind.AMBIGUOUS_REFERENCE;
                case SOURCE -> finding.kind() == ReviewFindingKind.UPSTREAM_PREREQUISITE &&
                        anchors.get(finding.primaryEvidence()) instanceof EvidenceAnchor.Stage stage &&
                        (stage.observation().stage() == AnalysisStage.SOURCE_IDENTITY
                                || stage.observation().stage() == AnalysisStage.DEPENDENCY)
                        && (stage.observation() instanceof EvidenceAnchor.StageObservation.VerificationFailure
                            || stage.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticFinding d
                            && d.diagnostic().severity() == DiagnosticSeverity.ERROR
                            || stage.observation() instanceof EvidenceAnchor.StageObservation.DiagnosticAlternatives d
                            && errorAlternative(d));
            };
        }

        boolean affects(RequirementCondition condition, ReviewFinding finding) {
            var anchor = anchors.get(finding.primaryEvidence());
            return switch (condition) {
                case RequirementCondition.Stage s -> anchor.analysisStage().filter(s.stage()::equals).isPresent()
                        && (finding.kind() == ReviewFindingKind.UPSTREAM_PREREQUISITE || finding.kind() == ReviewFindingKind.CONTRADICTORY_EVIDENCE);
                case RequirementCondition.Capability c -> anchor instanceof EvidenceAnchor.Construct construct
                        && construct.obligation().kind() == c.kind()
                        && (construct.outcome().isEmpty() || construct.outcome().orElseThrow() instanceof ObligationOutcome.EvidenceGap
                        || construct.outcome().orElseThrow() instanceof ObligationOutcome.Classified classified
                        && (classified.disposition() == ConstructDisposition.RECOGNIZED_UNSUPPORTED
                            || classified.disposition() == ConstructDisposition.UNCLASSIFIED
                            || classified.exclusion().isPresent() && !validExclusion(construct, classified)));
                case RequirementCondition.Integrity i -> integrityFinding(i.kind(), finding);
                case RequirementCondition.Prerequisite p -> p == RequirementCondition.Prerequisite.MATCHING_IDENTITIES
                        ? finding.kind() == ReviewFindingKind.IDENTITY_MISMATCH || anchor instanceof EvidenceAnchor.Identity
                        : finding.kind() != ReviewFindingKind.JUSTIFIED_EXCLUSION && (finding.kind() != ReviewFindingKind.COMPUTED_EXPRESSION
                                || anchor instanceof EvidenceAnchor.Construct c && c.outcome().orElse(null) instanceof ObligationOutcome.Classified v
                                    && v.disposition() == ConstructDisposition.RECOGNIZED_UNSUPPORTED)
                            && finding.kind() != ReviewFindingKind.DUPLICATE_DECLARATION && finding.kind() != ReviewFindingKind.UNRESOLVED_REFERENCE
                            && finding.kind() != ReviewFindingKind.AMBIGUOUS_REFERENCE;
            };
        }
    }

    private record Answer(RequirementDisposition disposition, BlockingReason reason, ExclusionRule exclusion, Set<EvidenceId> evidence, String rationale) {}
    private static Answer yes(Set<EvidenceId> evidence, String rationale) { return new Answer(SATISFIED, null, null, evidence, rationale); }
    private static Answer no(BlockingReason reason, Set<EvidenceId> evidence, String rationale) { return new Answer(UNSATISFIED, reason, null, evidence, rationale); }
    private static Answer unknown(BlockingReason reason, Set<EvidenceId> evidence, String rationale) { return new Answer(UNDETERMINED, reason, null, evidence, rationale); }
}
