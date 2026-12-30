package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.*;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Independently authored metadata only. No historical source or runtime. */
final class ReviewFixtures {
    static final SourcePath ENTRY = new SourcePath("z-entry.zil");
    static final SourcePath SECOND = new SourcePath("a-second.zil");
    static final ZilParseRequest SOURCE = new ZilParseRequest(
            new SourceRevision("https://example.invalid/synthetic", new GitRevision("a".repeat(40))),
            1, "000001", ENTRY, StandardCharsets.UTF_8, new ZilBuildOptions(Map.of()));
    static final ToolIdentity TOOL = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0",
            new GitRevision("b".repeat(40)));
    static final ImportIdentity IMPORT = new ImportIdentity(SOURCE, TOOL);
    static final SourceManifest MANIFEST = new SourceManifest(1, SOURCE, List.of(
            new SourceFileEntry(ENTRY, 100, new Sha256Digest("1".repeat(64))),
            new SourceFileEntry(SECOND, 100, new Sha256Digest("2".repeat(64)))));
    static final CoverageScope SCOPE = new CoverageScope(MANIFEST, List.of(ENTRY, SECOND),
            Optional.of(List.of()), List.of());
    static final EvidenceSnapshot SNAPSHOT = EvidenceSnapshot.of(IMPORT, CoverageProfileIdentity.INITIAL,
            SCOPE, new Sha256Digest("3".repeat(64)));
    static final EvidenceSnapshot MISSING = new EvidenceSnapshot(Optional.of(SOURCE), Optional.of(TOOL),
            Optional.of(CoverageProfileIdentity.INITIAL), Optional.of(SCOPE), Optional.empty());
    static final EligibilityContext MATCHING = new EligibilityContext(SNAPSHOT, SNAPSHOT);
    static final PolicyIdentity POLICY_ID = new PolicyIdentity(new ConsumerIdentity("synthetic-reference"),
            "strict-reference", "1.0.0");
    static final RequirementId IDENTITY_REQ = new RequirementId("identity");
    static final RequirementId CAPABILITY_REQ = new RequirementId("capability");
    static final EligibilityRequirement IDENTITY = new EligibilityRequirement(IDENTITY_REQ,
            RequirementCondition.Prerequisite.MATCHING_IDENTITIES, "Match the evidence identities", List.of());
    static final EligibilityRequirement CAPABILITY = new EligibilityRequirement(CAPABILITY_REQ,
            new RequirementCondition.Capability(CoverageObligationKind.READER_CONSTRUCT),
            "Support applicable reader obligations", List.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION));
    // Synthetic model population, not the registered strict reference policy of Task 8d.
    static final ConsumerPolicy POLICY = new ConsumerPolicy(POLICY_ID, PolicyScope.STRICT_STATIC_REFERENCE,
            "Synthetic model consistency test", List.of(IDENTITY, CAPABILITY));
    static final UpstreamCoverage COMPLETE = new UpstreamCoverage(AssessmentExecutionStatus.COMPLETE,
            LanguageCoverageStatus.COMPLETE);
    static final ProcessingAccounting COUNTS = new ProcessingAccounting(5, 2, 12, Optional.empty());
    static final EvidenceId PROOF_ID = new EvidenceId("stage-proof");
    static final EvidenceId SUPPORTED_ID = new EvidenceId("supported");
    static final EvidenceId EXCLUDED_ID = new EvidenceId("excluded");
    static final EvidenceId UNSUPPORTED_ID = new EvidenceId("unsupported");
    static final FindingId GAP_ID = new FindingId("gap");
    private ReviewFixtures() {}

    static SourceSpan span(SourcePath path, int offset) {
        return new SourceSpan(path, new SourcePosition(offset, 1, offset + 1),
                new SourcePosition(offset + 1, 1, offset + 2));
    }

    static CoverageEvidence coverageEvidence(CoverageLocation location, AnalysisStage stage) {
        return new CoverageEvidence(IMPORT, MANIFEST, stage, location, "synthetic-proof", "fixture",
                "Independently supplied evidence representation", Optional.empty(), Optional.empty(), List.of());
    }

    static EvidenceAnchor.Stage proof(EvidenceSnapshot snapshot) {
        return new EvidenceAnchor.Stage(PROOF_ID, snapshot, new EvidenceAnchor.StageObservation.Proof(
                coverageEvidence(new CoverageLocation.PrerequisiteLocation(AnalysisStage.SOURCE_IDENTITY,
                        Optional.empty()), AnalysisStage.SOURCE_IDENTITY)));
    }

    static EvidenceAnchor.Construct construct(EvidenceId id, EvidenceSnapshot snapshot, SourcePath path,
                                               int offset, String role, ConstructDisposition disposition) {
        var location = new CoverageLocation.SourceOccurrenceLocation(new SourceProvenance(0, span(path, offset)));
        var obligation = new CoverageObligationId(CoverageObligationKind.READER_CONSTRUCT, location, role);
        var exclusion = disposition == ConstructDisposition.SUPPRESSED
                ? Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION) : Optional.<ExclusionRule>empty();
        var outcome = new ObligationOutcome.Classified(obligation, disposition,
                List.of(coverageEvidence(location, AnalysisStage.COMPLETENESS)), "Supplied outcome", exclusion);
        return new EvidenceAnchor.Construct(id, snapshot, obligation, Optional.of(outcome));
    }

    static EvidenceAnchor.Construct supported(EvidenceSnapshot snapshot) {
        return construct(SUPPORTED_ID, snapshot, ENTRY, 3, "supported", ConstructDisposition.SUPPORTED);
    }

    static EvidenceAnchor.Construct excluded(EvidenceSnapshot snapshot) {
        return construct(EXCLUDED_ID, snapshot, ENTRY, 4, "suppressed", ConstructDisposition.SUPPRESSED);
    }

    static EvidenceAnchor.Construct unsupported(EvidenceSnapshot snapshot) {
        return construct(UNSUPPORTED_ID, snapshot, ENTRY, 5, "unsupported", ConstructDisposition.RECOGNIZED_UNSUPPORTED);
    }

    static ReviewFinding finding(FindingId id, ReviewFindingKind kind, EvidenceId evidence) {
        return new ReviewFinding(id, kind, evidence, List.of(evidence), "Original finding");
    }

    static ReviewReport report(EvidenceSnapshot snapshot, List<EvidenceAnchor> evidence, List<ReviewFinding> findings) {
        return new ReviewReport(snapshot, Optional.of(COMPLETE), EvaluationExecutionStatus.COMPLETE, true,
                evidence, findings, COUNTS, "Supplied complete review");
    }

    static RequirementOutcome satisfied(RequirementId id, EvidenceId evidence) {
        return new RequirementOutcome(id, RequirementDisposition.SATISFIED, List.of(evidence), Optional.empty(),
                Optional.empty(), "Positive supplied evidence");
    }

    static RequirementOutcome excludedOutcome() {
        return new RequirementOutcome(CAPABILITY_REQ, RequirementDisposition.NOT_APPLICABLE,
                List.of(EXCLUDED_ID), Optional.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION),
                Optional.empty(), "Explicit rule and scope evidence");
    }

    static RequirementOutcome unsatisfied(RequirementId requirement, EvidenceId evidence, BlockingReason reason) {
        return new RequirementOutcome(requirement, RequirementDisposition.UNSATISFIED, List.of(evidence),
                Optional.empty(), Optional.of(reason), "Established violation");
    }

    static RequirementOutcome undetermined(RequirementId id) {
        return new RequirementOutcome(id, RequirementDisposition.UNDETERMINED, List.of(), Optional.empty(),
                Optional.of(BlockingReason.MISSING_EVIDENCE), "Evidence unavailable");
    }

    static EligibilityResult result(EligibilityContext context, ReviewReport report, EvaluationExecutionStatus execution,
                                    EligibilityStatus status, List<RequirementOutcome> outcomes, List<RequirementEffect> effects,
                                    boolean population, List<RequirementId> pending, List<BlockingReason> reasons) {
        return new EligibilityResult(Optional.of(POLICY_ID), Optional.of(POLICY), context, report, execution, status,
                outcomes, effects, new RequirementAccounting(population, pending, COUNTS), reasons, "Supplied decision");
    }

    static EligibilityResult eligible() {
        return result(MATCHING, report(SNAPSHOT, List.of(proof(SNAPSHOT), supported(SNAPSHOT)), List.of()),
                EvaluationExecutionStatus.COMPLETE, EligibilityStatus.ELIGIBLE,
                List.of(satisfied(IDENTITY_REQ, PROOF_ID), satisfied(CAPABILITY_REQ, SUPPORTED_ID)),
                List.of(), true, List.of(), List.of());
    }
}
