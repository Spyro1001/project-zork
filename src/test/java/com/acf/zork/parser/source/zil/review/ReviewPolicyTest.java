package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.ExclusionRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewPolicyTest {
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "bad id", "/absolute", "a/b", "\\host", "-bad", "a\n"})
    void stableIdsRejectInvalidText(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new ConsumerIdentity(invalid));
        assertThrows(IllegalArgumentException.class, () -> new RequirementId(invalid));
        assertThrows(IllegalArgumentException.class, () -> new FindingId(invalid));
        assertThrows(IllegalArgumentException.class, () -> new EvidenceId(invalid));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "1.0", "01.0.0", "1.0.0-SNAPSHOT", "1.0.0 ", "-1.0.0", ""})
    void versionsAreStable(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new PolicyIdentity(POLICY_ID.consumer(), POLICY_ID.name(), invalid));
    }

    @Test
    void identityIsCaseSensitiveAndVersioned() {
        assertNotEquals(POLICY_ID, new PolicyIdentity(POLICY_ID.consumer(), POLICY_ID.name(), "1.0.1"));
        assertNotEquals(POLICY_ID, new PolicyIdentity(new ConsumerIdentity("Synthetic-reference"), POLICY_ID.name(), "1.0.0"));
        assertNotEquals(POLICY_ID, new PolicyIdentity(POLICY_ID.consumer(), "another-policy", "1.0.0"));
        assertEquals(new RequirementId("identity"), IDENTITY_REQ);
        assertEquals(new RequirementId("identity").hashCode(), IDENTITY_REQ.hashCode());
    }

    @Test
    void policyPopulationIsIndependentAndSorted() {
        var mutable = new ArrayList<>(List.of(IDENTITY, CAPABILITY));
        var policy = new ConsumerPolicy(POLICY_ID, PolicyScope.STRICT_STATIC_REFERENCE, POLICY.purpose(), mutable);
        mutable.clear();
        assertEquals(List.of(CAPABILITY, IDENTITY), policy.requirements());
        assertEquals(POLICY, policy);
        assertEquals(POLICY.hashCode(), policy.hashCode());
        assertThrows(UnsupportedOperationException.class, () -> policy.requirements().clear());
    }

    @Test
    void policyRejectsEmptyDuplicateNullAndBlankPopulation() {
        assertThrows(IllegalArgumentException.class, () -> new ConsumerPolicy(POLICY_ID, POLICY.scope(), "purpose", List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ConsumerPolicy(POLICY_ID, POLICY.scope(), "purpose", List.of(IDENTITY, IDENTITY)));
        assertThrows(NullPointerException.class, () -> new ConsumerPolicy(POLICY_ID, POLICY.scope(), "purpose", Arrays.asList(IDENTITY, null)));
        assertThrows(IllegalArgumentException.class, () -> new ConsumerPolicy(POLICY_ID, POLICY.scope(), " ", POLICY.requirements()));
    }

    @Test
    void exclusionsAreExplicitAndImmutable() {
        var mutable = new ArrayList<>(List.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION));
        var requirement = new EligibilityRequirement(CAPABILITY_REQ, CAPABILITY.condition(), CAPABILITY.description(), mutable);
        mutable.clear();
        assertEquals(CAPABILITY, requirement);
        assertThrows(UnsupportedOperationException.class, () -> requirement.allowedExclusions().clear());
        assertThrows(IllegalArgumentException.class, () -> new EligibilityRequirement(IDENTITY_REQ, IDENTITY.condition(),
                "Cannot exclude a mandatory prerequisite", requirement.allowedExclusions()));
        assertThrows(IllegalArgumentException.class, () -> new EligibilityRequirement(CAPABILITY_REQ, CAPABILITY.condition(),
                "Duplicates", List.of(ExclusionRule.ESTABLISHED_READER_SUPPRESSION, ExclusionRule.ESTABLISHED_READER_SUPPRESSION)));
    }

    @Test
    void snapshotsDistinguishMissingEvidenceFromDifferentIdentities() {
        assertTrue(SNAPSHOT.fullyIdentified());
        assertFalse(MISSING.fullyIdentified());
        assertTrue(MATCHING.fullyMatching());
        assertFalse(new EligibilityContext(SNAPSHOT, MISSING).fullyMatching());
        assertFalse(new EligibilityContext(MISSING, MISSING).fullyMatching());
        var other = new EvidenceSnapshot(SNAPSHOT.source(), SNAPSHOT.importer(), SNAPSHOT.profile(),
                SNAPSHOT.scope(), Optional.of(new com.acf.zork.parser.source.zil.manifest.Sha256Digest("4".repeat(64))));
        assertTrue(other.fullyIdentified());
        assertFalse(new EligibilityContext(SNAPSHOT, other).fullyMatching());
        assertNotEquals(SNAPSHOT, other);
    }

    @Test
    void absentIdentityComponentsRetainedIndependently() {
        var fields = List.of(SNAPSHOT.source(), SNAPSHOT.importer(), SNAPSHOT.profile(), SNAPSHOT.scope(), SNAPSHOT.evidenceDigest());
        assertTrue(fields.stream().allMatch(Optional::isPresent));
        assertFalse(new EvidenceSnapshot(Optional.empty(), SNAPSHOT.importer(), SNAPSHOT.profile(), SNAPSHOT.scope(), SNAPSHOT.evidenceDigest()).fullyIdentified());
        assertFalse(new EvidenceSnapshot(SNAPSHOT.source(), Optional.empty(), SNAPSHOT.profile(), SNAPSHOT.scope(), SNAPSHOT.evidenceDigest()).fullyIdentified());
        assertFalse(new EvidenceSnapshot(SNAPSHOT.source(), SNAPSHOT.importer(), Optional.empty(), SNAPSHOT.scope(), SNAPSHOT.evidenceDigest()).fullyIdentified());
        assertFalse(new EvidenceSnapshot(SNAPSHOT.source(), SNAPSHOT.importer(), SNAPSHOT.profile(), Optional.empty(), SNAPSHOT.evidenceDigest()).fullyIdentified());
        assertThrows(NullPointerException.class, () -> new EvidenceSnapshot(null, SNAPSHOT.importer(), SNAPSHOT.profile(), SNAPSHOT.scope(), SNAPSHOT.evidenceDigest()));
    }
}
