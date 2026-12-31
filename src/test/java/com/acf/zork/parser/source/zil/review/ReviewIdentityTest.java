package com.acf.zork.parser.source.zil.review;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.manifest.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static com.acf.zork.parser.source.zil.review.ReviewFixtures.*;
import static com.acf.zork.parser.source.zil.review.ReviewAggregationFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static com.acf.zork.parser.source.zil.review.ReviewFindingKind.*;
import static org.junit.jupiter.api.Assertions.*;

class ReviewIdentityTest {
    private final ReviewFindingAggregator aggregator = new ReviewFindingAggregator();

    @Test void digestIsAClaimNotPartOfOccurrenceIdentity() {
        var assessment = assessment(List.of(outcome(READER_CONSTRUCT, 5, "reader-evaluation",
                RECOGNIZED_UNSUPPORTED)), List.of());
        var differentDigest = EvidenceSnapshot.of(IMPORT, CoverageProfileIdentity.INITIAL, SCOPE,
                new Sha256Digest("5".repeat(64)));
        var a = aggregator.aggregate(ReviewAggregationInput.of(MATCHING, assessment));
        var b = aggregator.aggregate(ReviewAggregationInput.of(new EligibilityContext(differentDigest, differentDigest), assessment));
        assertEquals(a.findings(), b.findings());
        assertEquals(a.evidence().stream().map(EvidenceAnchor::id).toList(),
                b.evidence().stream().map(EvidenceAnchor::id).toList());
        assertNotEquals(a.observed(), b.observed());
    }

    @Test void sourceScopeMismatchPreservesActualPopulationWithoutRelabeling() {
        var assessment = assessment(List.of(outcome(READER_CONSTRUCT, 5, "reader-evaluation",
                RECOGNIZED_UNSUPPORTED)), List.of());
        var narrower = new CoverageScope(MANIFEST, List.of(ENTRY), Optional.of(List.of(SECOND)), List.of());
        var claim = EvidenceSnapshot.of(IMPORT, CoverageProfileIdentity.INITIAL, narrower,
                SNAPSHOT.evidenceDigest().orElseThrow());
        var report = aggregator.aggregate(ReviewAggregationInput.of(new EligibilityContext(claim, claim), assessment));
        assertFalse(report.exhaustive());
        assertEquals(claim, report.observed());
        assertEquals(1, findings(report, IDENTITY_MISMATCH).size());
        assertTrue(report.evidence().stream().filter(EvidenceAnchor.Construct.class::isInstance)
                .allMatch(anchor -> anchor.snapshot().scope().equals(Optional.of(SCOPE))
                        && anchor.snapshot().evidenceDigest().isEmpty()));
        assertTrue(report.evidence().stream().anyMatch(anchor -> anchor instanceof EvidenceAnchor.Identity identity
                && identity.field() == EvidenceAnchor.IdentityField.EVIDENCE_SCOPE && !identity.fieldMatches()));
    }

    @Test void differentTypedRolesAtIdenticalCoordinatesRemainIndependentlyIdentified() {
        var a = outcome(READER_CONSTRUCT, 5, "reader-evaluation", RECOGNIZED_UNSUPPORTED);
        var b = outcome(READER_CONSTRUCT, 5, "reader-context", RECOGNIZED_UNSUPPORTED);
        var report = aggregator.aggregate(input(List.of(a, b), List.of()));
        assertEquals(2, report.findings().size());
        assertNotEquals(report.findings().getFirst().id(), report.findings().getLast().id());
        assertNotEquals(report.findings().getFirst().primaryEvidence(), report.findings().getLast().primaryEvidence());
    }
}
