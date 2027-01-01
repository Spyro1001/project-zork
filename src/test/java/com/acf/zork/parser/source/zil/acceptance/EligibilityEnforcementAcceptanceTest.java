package com.acf.zork.parser.source.zil.acceptance;

import com.acf.zork.parser.source.zil.completeness.CoverageProfileIdentity;
import com.acf.zork.parser.source.zil.completeness.CoverageScope;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.review.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;

import static com.acf.zork.parser.source.zil.acceptance.EligibilityAcceptanceSource.*;
import static org.junit.jupiter.api.Assertions.*;

class EligibilityEnforcementAcceptanceTest {
    @TempDir Path root;

    @Test void wrongRequestPolicyAndMissingDecisionNeverEnterConsumer() throws Exception {
        var input = single(root, "");
        var positive = evaluate(input);
        assertEquals(EligibilityStatus.ELIGIBLE, positive.eligibility());
        for (var different : List.of(
                new PolicyIdentity(new ConsumerIdentity("another-consumer"), POLICY.name(), POLICY.version()),
                new PolicyIdentity(POLICY.consumer(), POLICY.name(), "2.0.0"))) {
            rejected(different, input, positive);
            var blocked = new EligibilityEvaluator().evaluate(different, input);
            assertEquals(EligibilityStatus.BLOCKED, blocked.eligibility());
            assertFalse(blocked.accounting().populationEstablished());
            rejected(different, input, blocked);
        }
        rejected(null, input, positive);
        rejected(POLICY, input, null);
        rejected(POLICY, null, positive);
        permitted(input, positive);
    }

    @Test void currentSourceImporterAndManifestChangesRejectPriorPositiveDecision() throws Exception {
        var original = single(root.resolve("original"), "");
        var prior = evaluate(original);
        var alternatives = List.of(
                pipeline(root.resolve("source"), single(""), List.of(ROOT), List.of(), "5", "4"),
                pipeline(root.resolve("importer"), single(""), List.of(ROOT), List.of(), "3", "6"),
                single(root.resolve("bytes"), "<ROUTINE MEASURE ()>"),
                pipeline(root.resolve("manifest"), multi(), List.of(ROOT, DEP), List.of(UNUSED)));
        for (var alternative : alternatives) {
            var fresh = evaluate(alternative);
            assertEquals(EligibilityStatus.ELIGIBLE, fresh.eligibility());
            assertNotEquals(EvidenceSnapshotBinder.fingerprint(original), EvidenceSnapshotBinder.fingerprint(alternative));
            rejected(POLICY, alternative, prior);
            permitted(alternative, fresh);
        }
    }

    @Test void mismatchedExpectedProfileScopeAndDigestFailEvenWithPositiveOldDecision() throws Exception {
        var current = single(root, "");
        var original = evaluate(current);
        var s = current.context().observed();
        var missingScope = new EvidenceSnapshot(s.source(), s.importer(), s.profile(), Optional.empty(), s.evidenceDigest());
        var wrongProfile = new EvidenceSnapshot(s.source(), s.importer(),
                Optional.of(new CoverageProfileIdentity(PROFILE.name(), "2.0.0")), s.scope(), s.evidenceDigest());
        var wrongDigest = withDigest(s, new Sha256Digest("f".repeat(64)));
        for (var expected : List.of(missingScope, wrongProfile, wrongDigest)) {
            var changed = context(current, new EligibilityContext(expected, s));
            var blocked = evaluate(changed);
            assertEquals(EligibilityStatus.BLOCKED, blocked.eligibility());
            rejected(POLICY, changed, original);
        }
        var equalWrong = context(current, new EligibilityContext(wrongDigest, wrongDigest));
        assertEquals(EligibilityStatus.BLOCKED, evaluate(equalWrong).eligibility());
        rejected(POLICY, equalWrong, original);
    }

    @Test void alteredRecordAndBlockedDecisionCannotAuthorizeOtherwiseValidSource() throws Exception {
        var current = single(root.resolve("current"), "");
        var original = evaluate(current);
        var altered = new EligibilityResult(original.requestedPolicy(), original.policy(), original.context(),
                original.review(), original.execution(), original.eligibility(), original.outcomes(),
                original.effects(), original.accounting(), original.blockingReasons(), "Altered decision rationale");
        rejected(POLICY, current, altered);
        var bad = single(root.resolve("bad"), "<UNKNOWN-SYNTHETIC>");
        var blocked = evaluate(bad);
        rejected(POLICY, bad, blocked);
        rejected(POLICY, current, blocked);
        permitted(current, original);
    }
    @Test void differentEstablishedPartitionRejectsEvenWhenManifestAndDigestAreUnchanged() throws Exception {
        var current = pipeline(root, multi(), List.of(ROOT, DEP), List.of(UNUSED));
        var decision = evaluate(current);
        var s = current.context().observed();
        var differentScope = new CoverageScope(s.scope().orElseThrow().manifest(),
                List.of(ROOT), Optional.of(List.of(DEP, UNUSED)), List.of());
        var other = new EvidenceSnapshot(s.source(), s.importer(), s.profile(), Optional.of(differentScope), s.evidenceDigest());
        var mismatched = context(current, new EligibilityContext(other, s));
        assertEquals(EligibilityStatus.BLOCKED, evaluate(mismatched).eligibility());
        rejected(POLICY, mismatched, decision);
    }

    @Test void failedAndIncompleteDecisionRecordsRejectedForEligibleCurrentInput() throws Exception {
        var current = single(root, "");
        var full = evaluate(current);
        assertEquals(EligibilityStatus.ELIGIBLE, full.eligibility());
        var partial = new EligibilityEvaluator().evaluate(Optional.of(POLICY), current,
                new EligibilityEvaluationLimits(0, 4194304, 4194304, 4194304));
        assertEquals(EvaluationExecutionStatus.INCOMPLETE, partial.execution());
        rejected(POLICY, current, partial);
        var failed = new EligibilityResult(full.requestedPolicy(), full.policy(), full.context(),
                full.review(), EvaluationExecutionStatus.FAILED, EligibilityStatus.BLOCKED,
                List.of(), List.of(), new RequirementAccounting(true,
                full.policy().orElseThrow().requirements().stream().map(EligibilityRequirement::id).toList(),
                new ProcessingAccounting(0, 0, 0, Optional.empty())),
                List.of(BlockingReason.FAILED_EVALUATION), "Synthetic failed evaluation record");
        partition(failed);
        rejected(POLICY, current, failed);
        permitted(current, full);
    }
}
