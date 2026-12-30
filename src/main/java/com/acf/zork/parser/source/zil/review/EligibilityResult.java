package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.ObligationOutcome;
import java.util.*;

/** Passive, policy-relative decision and its evidence. Structural checks
 * rule out obviously contradictory supplied decisions; only the evaluator and
 * consumer enforcement boundary can establish that the claims are justified.
 * In particular, constructing an instance is not authority to build an artifact. */
public record EligibilityResult(Optional<PolicyIdentity> requestedPolicy, Optional<ConsumerPolicy> policy,
                                EligibilityContext context, ReviewReport review,
                                EvaluationExecutionStatus execution, EligibilityStatus eligibility,
                                List<RequirementOutcome> outcomes, List<RequirementEffect> effects,
                                RequirementAccounting accounting, List<BlockingReason> blockingReasons,
                                String rationale) {
    public EligibilityResult {
        Objects.requireNonNull(requestedPolicy, "requestedPolicy");
        Objects.requireNonNull(policy, "policy");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(review, "review");
        Objects.requireNonNull(execution, "execution");
        Objects.requireNonNull(eligibility, "eligibility");
        Objects.requireNonNull(accounting, "accounting");
        ReviewValues.nonblank(rationale, "rationale");
        ReviewValues.require(review.observed().equals(context.observed()),
                "Review must identify the decision's observed evidence");
        outcomes = ReviewValues.ordered(outcomes, RequirementOutcome::requirement,
                Comparator.comparing(RequirementOutcome::requirement));
        effects = ReviewValues.ordered(effects, effect -> new EffectKey(effect.requirement(), effect.finding()),
                Comparator.comparing(RequirementEffect::requirement).thenComparing(RequirementEffect::finding));
        blockingReasons = ReviewValues.ordered(blockingReasons, reason -> reason, Comparator.comparing(Enum::name));

        var requirements = ReviewValues.index(policy.map(ConsumerPolicy::requirements).orElse(List.of()),
                EligibilityRequirement::id);
        var byOutcome = ReviewValues.index(outcomes, RequirementOutcome::requirement);
        var evidence = ReviewValues.index(review.evidence(), EvidenceAnchor::id);
        var findings = ReviewValues.index(review.findings(), ReviewFinding::id);
        var accounted = new HashSet<>(byOutcome.keySet());
        for (var pending : accounting.pending()) {
            ReviewValues.require(accounted.add(pending), "Pending and evaluated requirements must be disjoint");
        }
        ReviewValues.require(accounted.equals(requirements.keySet()), "Accounted requirements must conserve the policy population");
        ReviewValues.require(policy.isPresent() || !accounting.populationEstablished(),
                "An unavailable policy cannot establish a requirement population");
        ReviewValues.require(execution != EvaluationExecutionStatus.COMPLETE || accounting.pending().isEmpty(),
                "A completed evaluation cannot retain pending requirements");
        ReviewValues.require(accounting.processing().exhaustedLimit().isEmpty()
                        || execution != EvaluationExecutionStatus.COMPLETE,
                "Exhausted evaluation cannot claim completed execution");

        for (var anchor : review.evidence()) {
            if (anchor instanceof EvidenceAnchor.Policy rule && policy.isPresent()
                    && policy.orElseThrow().identity().equals(rule.policy())) {
                var requirement = requirements.get(rule.requirement());
                ReviewValues.require(requirement != null, "Policy anchor references an unknown requirement");
                ReviewValues.require(rule.exclusion().map(requirement.allowedExclusions()::contains).orElse(true),
                        "Policy anchor references an undeclared exclusion");
            }
        }

        var recordedReasons = new HashSet<>(blockingReasons);
        for (var outcome : outcomes) {
            var requirement = requirements.get(outcome.requirement());
            ReviewValues.require(evidence.keySet().containsAll(outcome.evidence()),
                    "Outcome references unknown evidence");
            ReviewValues.require(outcome.exclusion().map(requirement.allowedExclusions()::contains).orElse(true),
                    "Outcome references an undeclared exclusion");
            ReviewValues.require(outcome.blockingReason().map(recordedReasons::contains).orElse(true),
                    "Decision must retain each blocking outcome reason");
            if (outcome.disposition() == RequirementDisposition.SATISFIED) {
                // Required representation, not a check of the truth or applicability
                // of the producer's evidence. Policy text alone cannot be positive evidence.
                ReviewValues.require(outcome.evidence().stream().map(evidence::get)
                                .anyMatch(EligibilityResult::positiveRepresentation),
                        "Established satisfaction needs positive non-policy evidence");
            } else if (outcome.disposition() == RequirementDisposition.NOT_APPLICABLE) {
                ReviewValues.require(outcome.evidence().stream().map(evidence::get)
                                .anyMatch(anchor -> exclusionRepresentation(requirement, outcome, anchor)),
                        "Exclusion must retain matching construct or category scope evidence");
            }
            for (var id : outcome.evidence()) {
                if (evidence.get(id) instanceof EvidenceAnchor.Policy rule) {
                    ReviewValues.require(policy.isPresent() && rule.policy().equals(policy.orElseThrow().identity())
                                    && rule.requirement().equals(outcome.requirement()),
                            "Outcome references another policy or requirement");
                }
            }
        }

        var outcomeEvidence = new HashMap<RequirementId, Set<EvidenceId>>();
        outcomes.forEach(outcome -> outcomeEvidence.put(outcome.requirement(), Set.copyOf(outcome.evidence())));
        var findingEvidence = new HashMap<FindingId, Set<EvidenceId>>();
        review.findings().forEach(finding -> findingEvidence.put(finding.id(), Set.copyOf(finding.evidence())));

        // Resolve links by identity. A finding may affect multiple requirements;
        // each pair is unique and evidence must be retained by the outcome.
        for (var effect : effects) {
            var outcome = byOutcome.get(effect.requirement());
            var finding = findings.get(effect.finding());
            ReviewValues.require(outcome != null && finding != null, "Effect references an unknown outcome or finding");
            ReviewValues.require(evidence.keySet().containsAll(effect.evidence())
                            && outcomeEvidence.get(effect.requirement()).containsAll(effect.evidence())
                            && effect.evidence().stream().anyMatch(findingEvidence.get(effect.finding())::contains),
                    "Effect must link retained finding evidence to the requirement outcome");
        }

        if (eligibility == EligibilityStatus.ELIGIBLE) {
            ReviewValues.require(execution == EvaluationExecutionStatus.COMPLETE
                            && review.execution() == EvaluationExecutionStatus.COMPLETE && review.exhaustive()
                            && review.upstreamCoverage().filter(UpstreamCoverage::complete).isPresent(),
                    "Strict reference eligibility requires completed evaluation and exhaustive complete coverage/review");
            ReviewValues.require(context.fullyMatching(), "Eligible result requires matching complete evidence identities");
            ReviewValues.require(requestedPolicy.isPresent() && policy.isPresent()
                            && requestedPolicy.orElseThrow().equals(policy.orElseThrow().identity())
                            && accounting.populationEstablished() && accounting.pending().isEmpty(),
                    "Eligible result requires the requested, reconciled policy");
            ReviewValues.require(blockingReasons.isEmpty()
                            && outcomes.stream().anyMatch(outcome -> outcome.disposition() == RequirementDisposition.SATISFIED)
                            && outcomes.stream().allMatch(outcome -> outcome.disposition() == RequirementDisposition.SATISFIED
                            || outcome.disposition() == RequirementDisposition.NOT_APPLICABLE),
                    "Eligible result requires nonvacuous satisfaction and justified exclusions");
            ReviewValues.require(review.evidence().stream().noneMatch(anchor ->
                            anchor instanceof EvidenceAnchor.Construct construct
                                    && (construct.outcome().isEmpty()
                                    || !positiveConstruct(construct.outcome().orElseThrow()))),
                    "Strict complete coverage contradicts a retained missing or unsupported obligation");
            // Do not combine evidence from incompatible snapshots, even if
            // each individual outcome appears structurally satisfied.
            ReviewValues.require(review.evidence().stream().allMatch(anchor -> anchor.snapshot().equals(context.observed())
                            && (!(anchor instanceof EvidenceAnchor.Identity identity) || identity.context().equals(context))
                            && (!(anchor instanceof EvidenceAnchor.Policy rule) || rule.policy().equals(requestedPolicy.orElseThrow()))),
                    "Eligible result cannot contain incompatible evidence");
        } else {
            ReviewValues.require(!blockingReasons.isEmpty(), "Blocked decision requires an explicit reason");
            ReviewValues.require(accounting.processing().exhaustedLimit().isEmpty()
                            && review.accounting().exhaustedLimit().isEmpty()
                            || recordedReasons.contains(BlockingReason.RESOURCE_EXHAUSTION),
                    "Blocked decision must retain resource exhaustion");
        }
    }

    private record EffectKey(RequirementId requirement, FindingId finding) {}

    private static boolean positiveRepresentation(EvidenceAnchor anchor) {
        return switch (anchor) {
            case EvidenceAnchor.Construct construct -> construct.outcome()
                    .filter(EligibilityResult::positiveConstruct).isPresent();
            case EvidenceAnchor.Stage stage -> stage.observation() instanceof EvidenceAnchor.StageObservation.Proof
                    || stage.observation() instanceof EvidenceAnchor.StageObservation.Population;
            case EvidenceAnchor.Identity identity -> identity.fieldMatches();
            case EvidenceAnchor.Integrity ignored -> false;
            case EvidenceAnchor.Policy ignored -> false;
        };
    }

    /** Match supplied typed exclusion evidence to the named contractual slot.
     * Whether exclusion of an entire required category is actually justified
     * remains the evaluator's independent responsibility. */
    private static boolean exclusionRepresentation(EligibilityRequirement requirement, RequirementOutcome outcome,
                                                   EvidenceAnchor anchor) {
        if (!(requirement.condition() instanceof RequirementCondition.Capability capability)) return false;
        return switch (anchor) {
            case EvidenceAnchor.Construct construct -> construct.obligation().kind() == capability.kind()
                    && construct.outcome().filter(value -> value instanceof ObligationOutcome.Classified classified
                    && classified.exclusion().equals(outcome.exclusion())).isPresent();
            case EvidenceAnchor.Stage stage -> stage.observation() instanceof EvidenceAnchor.StageObservation.Population population
                    && population.proof().kind() == capability.kind();
            default -> false;
        };
    }

    private static boolean positiveConstruct(ObligationOutcome outcome) {
        return outcome instanceof ObligationOutcome.Classified classified
                && switch (classified.disposition()) {
                    case SUPPORTED, OUT_OF_SCOPE, SUPPRESSED -> true;
                    case RECOGNIZED_UNSUPPORTED, UNCLASSIFIED -> false;
                };
    }
}
