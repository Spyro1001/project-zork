package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.completeness.ExclusionRule;
import com.acf.zork.parser.source.zil.review.*;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** A reported decision, never an eligibility credential. */
public record ArtifactDecision(Optional<PolicyIdentity> requestedPolicy, Optional<PolicyIdentity> recognizedPolicy,
                               ArtifactOriginId expected, ArtifactOriginId observed,
                               Optional<UpstreamCoverage> upstreamCoverage,
                               EvaluationExecutionStatus reviewExecution, boolean reviewExhaustive,
                               ProcessingAccounting reviewAccounting, EvaluationExecutionStatus execution,
                               EligibilityStatus eligibility, boolean requirementPopulationEstablished,
                               ProcessingAccounting evaluationAccounting,
                               List<EvidenceId> reviewEvidence, List<FindingId> reviewFindings,
                               List<Outcome> outcomes, List<RequirementId> pending, List<Effect> effects,
                               List<BlockingReason> blockingReasons) {
    public record Outcome(RequirementId requirement, RequirementDisposition disposition, List<EvidenceId> evidence,
                          Optional<ExclusionRule> exclusion, Optional<BlockingReason> blockingReason) {
        public Outcome {
            tag(Objects.requireNonNull(requirement).value()); Objects.requireNonNull(disposition);
            evidence = sortedUnique(evidence); evidence.forEach(e -> tag(e.value()));
            Objects.requireNonNull(exclusion); Objects.requireNonNull(blockingReason);
            require((disposition == RequirementDisposition.NOT_APPLICABLE) == exclusion.isPresent()
                    && (disposition == RequirementDisposition.UNSATISFIED || disposition == RequirementDisposition.UNDETERMINED)
                    == blockingReason.isPresent(), "Outcome disposition differs from reason or exclusion");
            require(disposition == RequirementDisposition.UNDETERMINED || !evidence.isEmpty(), "Established outcome needs evidence");
            if (disposition == RequirementDisposition.UNSATISFIED)
                require(switch (blockingReason.orElseThrow()) {
                    case COVERAGE_GAP, UNSUPPORTED_CAPABILITY, INTEGRITY_DEFECT, FAILED_STAGE, IDENTITY_MISMATCH -> true;
                    default -> false;
                }, "Unsatisfied outcome needs established violation");
            if (disposition == RequirementDisposition.UNDETERMINED)
                require(switch (blockingReason.orElseThrow()) {
                    case COVERAGE_GAP, UNSUPPORTED_CAPABILITY, INTEGRITY_DEFECT -> false;
                    default -> true;
                }, "Undetermined outcome cannot assert established violation");
        }
    }
    public record Effect(RequirementId requirement, FindingId finding, List<EvidenceId> evidence) {
        public Effect {
            tag(Objects.requireNonNull(requirement).value()); tag(Objects.requireNonNull(finding).value());
            evidence = sortedUnique(evidence); evidence.forEach(e -> tag(e.value()));
            require(!evidence.isEmpty(), "Effect requires evidence");
        }
    }
    record EffectKey(RequirementId requirement, FindingId finding) {}
    public ArtifactDecision {
        Objects.requireNonNull(requestedPolicy); Objects.requireNonNull(recognizedPolicy);
        Objects.requireNonNull(expected); Objects.requireNonNull(observed); Objects.requireNonNull(upstreamCoverage);
        Objects.requireNonNull(reviewExecution); Objects.requireNonNull(reviewAccounting); Objects.requireNonNull(execution);
        Objects.requireNonNull(eligibility); Objects.requireNonNull(evaluationAccounting);
        reviewEvidence = sortedUnique(reviewEvidence); reviewFindings = sortedUnique(reviewFindings);
        reviewEvidence.forEach(e -> tag(e.value())); reviewFindings.forEach(f -> tag(f.value()));
        outcomes = sortedUnique(outcomes, Outcome::requirement, Comparator.comparing(Outcome::requirement));
        pending = sortedUnique(pending); pending.forEach(p -> tag(p.value()));
        effects = sortedUnique(effects, e -> new EffectKey(e.requirement(),e.finding()),
                Comparator.comparing(Effect::requirement).thenComparing(Effect::finding));
        blockingReasons = sortedUnique(blockingReasons, e -> e, Comparator.comparing(Enum::name));
        require(recognizedPolicy.isEmpty() || recognizedPolicy.equals(requestedPolicy)
                        && recognizedPolicy.orElseThrow().equals(StrictStaticReferencePolicy.ID),
                "Recognized policy must match the fixed requested contract");
        require(recognizedPolicy.isPresent() || !requirementPopulationEstablished, "Unknown policy has no established population");
        require(!reviewExhaustive || reviewExecution == EvaluationExecutionStatus.COMPLETE, "Incomplete review cannot be exhaustive");
        require(reviewAccounting.exhaustedLimit().isEmpty() || reviewExecution != EvaluationExecutionStatus.COMPLETE,
                "Exhausted review cannot be complete");
        require(evaluationAccounting.exhaustedLimit().isEmpty() || execution != EvaluationExecutionStatus.COMPLETE,
                "Exhausted evaluation cannot be complete");
        require(execution != EvaluationExecutionStatus.COMPLETE || pending.isEmpty(), "Complete evaluation has pending requirements");
        var known = recognizedPolicy.isPresent() ? index(StrictStaticReferencePolicy.POLICY.requirements(), EligibilityRequirement::id)
                : Map.<RequirementId,EligibilityRequirement>of();
        var accounted = new HashSet<>(pending);
        for (var o : outcomes) {
            require(accounted.add(o.requirement()), "Pending and evaluated requirement populations overlap");
            var r = known.get(o.requirement());
            require(r != null && o.exclusion().map(r.allowedExclusions()::contains).orElse(true), "Unknown requirement or exclusion");
            require(o.blockingReason().map(blockingReasons::contains).orElse(true), "Missing outcome blocking reason");
        }
        require(accounted.equals(known.keySet()), "Requirements do not conserve recognized population");
        if (eligibility == EligibilityStatus.ELIGIBLE) {
            require(expected.equals(observed) && recognizedPolicy.isPresent() && requirementPopulationEstablished
                    && execution == EvaluationExecutionStatus.COMPLETE && reviewExecution == EvaluationExecutionStatus.COMPLETE
                    && reviewExhaustive && upstreamCoverage.filter(UpstreamCoverage::complete).isPresent()
                    && blockingReasons.isEmpty() && pending.isEmpty()
                    && outcomes.stream().anyMatch(o -> o.disposition() == RequirementDisposition.SATISFIED)
                    && outcomes.stream().allMatch(o -> o.disposition() == RequirementDisposition.SATISFIED
                    || o.disposition() == RequirementDisposition.NOT_APPLICABLE), "Contradictory reported positive decision");
        } else {
            require(!blockingReasons.isEmpty(), "Blocked decision needs reason");
            require(reviewAccounting.exhaustedLimit().isEmpty() && evaluationAccounting.exhaustedLimit().isEmpty()
                    || blockingReasons.contains(BlockingReason.RESOURCE_EXHAUSTION), "Resource exhaustion must remain visible");
        }
    }
    void charge(Budget b) {
        b.records(1); requestedPolicy.ifPresent(p -> ArtifactEvidence.chargePolicy(p,b));
        recognizedPolicy.ifPresent(p -> ArtifactEvidence.chargePolicy(p,b));
        b.string(reviewExecution.name()); b.string(execution.name()); b.string(eligibility.name());
        b.records(2); reviewAccounting.exhaustedLimit().ifPresent(x -> b.string(x.name()));
        evaluationAccounting.exhaustedLimit().ifPresent(x -> b.string(x.name()));
        upstreamCoverage.ifPresent(c -> { b.records(1); b.string(c.execution().name()); b.string(c.coverage().name()); });
        b.links(reviewEvidence.size()); b.sort(reviewEvidence.size()); reviewEvidence.forEach(e -> b.string(e.value()));
        b.links(reviewFindings.size()); b.sort(reviewFindings.size()); reviewFindings.forEach(f -> b.string(f.value()));
        b.records(outcomes.size()); b.sort(outcomes.size()); b.links(pending.size()); b.sort(pending.size());
        pending.forEach(p -> b.string(p.value()));
        for (var o : outcomes) {
            b.string(o.requirement().value()); b.string(o.disposition().name()); b.links(o.evidence().size()); b.sort(o.evidence().size());
            o.evidence().forEach(e -> b.string(e.value())); o.exclusion().ifPresent(x -> b.string(x.name()));
            o.blockingReason().ifPresent(x -> b.string(x.name()));
        }
        b.records(effects.size()); b.sort(effects.size());
        for (var e : effects) {
            b.links(2L + e.evidence().size()); b.sort(e.evidence().size()); b.string(e.requirement().value()); b.string(e.finding().value());
            e.evidence().forEach(x -> b.string(x.value()));
        }
        b.sort(blockingReasons.size()); blockingReasons.forEach(x -> b.string(x.name()));
    }
}
