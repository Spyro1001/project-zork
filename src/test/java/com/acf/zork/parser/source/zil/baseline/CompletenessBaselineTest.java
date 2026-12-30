package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.completeness.AssessmentExecutionStatus;
import com.acf.zork.parser.source.zil.completeness.CompletenessSummary;
import com.acf.zork.parser.source.zil.completeness.LanguageCoverageStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Independent synthetic fixtures and authenticated reviewed metadata only. */
class CompletenessBaselineTest {
    @TempDir Path root;

    private static byte[] recordBytes() throws IOException {
        try (var stream = CompletenessBaseline.class.getResourceAsStream(CompletenessBaseline.RESOURCE)) {
            assertNotNull(stream);
            return stream.readAllBytes();
        }
    }

    private CompletenessCorpusReport.Candidate sample(ToolIdentity tool) throws IOException {
        var manifest = CorpusSyntheticFixtures.write(root, "root.zil",
                Map.of("root.zil", "<MYSTERY-SYNTHETIC> <OBJECT INSTRUMENT (CALIBRATION 42)>"));
        return CompletenessCorpusReport.characterize("sample", root, manifest, tool);
    }

    private static CompletenessBaseline.Reviewed reviewed(CompletenessCorpusReport.Candidate candidate,
                                                         ToolIdentity tool) {
        return new CompletenessBaseline.Reviewed(candidate.id(), candidate.manifestSha256(), candidate.sha256(),
                candidate.reportBytes().length, tool.implementationRevision(), candidate.execution(),
                candidate.coverage(), candidate.counts(), candidate.upstreamDiagnostics());
    }

    private static CompletenessCorpusReport.Candidate copy(CompletenessCorpusReport.Candidate c, String id,
                                                           String manifestSha256, boolean exhaustive, byte[] bytes) {
        return new CompletenessCorpusReport.Candidate(id, manifestSha256, c.execution(), c.coverage(),
                exhaustive, c.counts(), c.upstreamDiagnostics(), bytes);
    }

    @Test void approvedRecordRetainsExactReviewedIdentityAndCounts() throws Exception {
        var baseline = CompletenessBaseline.loadReviewed();
        assertEquals("zork1", baseline.id());
        assertEquals("63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33",
                baseline.manifestSha256());
        assertEquals("799fcedefc63503581f3386e21bbee871c706d6d5eb396bc428a8ae777cedf86",
                baseline.reportSha256());
        assertEquals(20_534_952, baseline.reportByteLength());
        assertEquals("96174c5d7ff1c97d978c507e6a34a264a4dc8aa9", baseline.reviewedRevision().value());
        assertEquals(AssessmentExecutionStatus.COMPLETE, baseline.execution());
        assertEquals(LanguageCoverageStatus.PARTIAL, baseline.coverage());
        assertEquals(new CompletenessSummary(23_168, 15_173, 1_167, 764, 5_763, 301, 0, 0), baseline.counts());
        assertEquals(245, baseline.diagnostics());
        CompletenessBaseline.requireReviewedManifest(baseline, HistoricalBaseline.loadReviewed());
    }

    @Test void editedTruncatedOversizedOrMissingReviewRecordFailsClosed() throws Exception {
        var bytes = recordBytes();
        bytes[0] ^= 1;
        assertThrows(AssertionError.class, () -> CompletenessBaseline.readReviewed(new ByteArrayInputStream(bytes)));
        assertThrows(AssertionError.class, () -> CompletenessBaseline.readReviewed(new ByteArrayInputStream(new byte[0])));
        assertThrows(AssertionError.class, () -> CompletenessBaseline.readReviewed(new ByteArrayInputStream(new byte[16_385])));
        assertThrows(IOException.class, () -> CompletenessBaseline.readReviewed(null));
    }

    @Test void approvedSyntheticReportVerifiesWithoutModifyingAnyBytes() throws Exception {
        var tool = CorpusSyntheticFixtures.TOOL;
        var original = sample(tool);
        var originalBytes = original.reportBytes();
        var review = reviewed(original, tool);
        var resourceBefore = recordBytes();
        var sourceBefore = Files.readAllBytes(root.resolve("root.zil"));
        CompletenessBaseline.verify(review, original, tool);
        CompletenessBaseline.verify(review, sample(tool), tool);
        assertArrayEquals(originalBytes, original.reportBytes());
        assertArrayEquals(sourceBefore, Files.readAllBytes(root.resolve("root.zil")));
        assertArrayEquals(resourceBefore, recordBytes());
        try (var files = Files.list(root)) {
            assertEquals(1L, files.count());
        }
    }

    @Test void futureImporterRevisionsVerifyWithoutDisregardingAnyOtherByte() throws Exception {
        var firstTool = CorpusSyntheticFixtures.TOOL;
        var original = sample(firstTool);
        var review = reviewed(original, firstTool);
        for (var revision : new String[]{"3".repeat(40), "4".repeat(64)}) {
            var nextTool = CorpusPrerequisites.tool(revision);
            var actual = sample(nextTool);
            var bytesBefore = actual.reportBytes();
            assertNotEquals(original.sha256(), actual.sha256());
            assertArrayEquals(original.reportBytes(),
                    CompletenessBaseline.withReviewedRevision(bytesBefore, nextTool, firstTool.implementationRevision()));
            CompletenessBaseline.verify(review, actual, nextTool);
            assertArrayEquals(bytesBefore, actual.reportBytes());
        }
    }

    @Test void meaningfulReportMutationFailsEvenWithUnchangedAccounting() throws Exception {
        var tool = CorpusSyntheticFixtures.TOOL;
        var c = sample(tool);
        var encoded = new String(c.reportBytes(), StandardCharsets.UTF_8);
        var altered = encoded.replace("\"schemaVersion\":1", "\"schemaVersion\":2");
        assertNotEquals(encoded, altered);
        var changed = copy(c, c.id(), c.manifestSha256(), true, altered.getBytes(StandardCharsets.UTF_8));
        assertEquals(c.counts(), changed.counts());
        assertThrows(AssertionError.class, () -> CompletenessBaseline.verify(reviewed(c, tool), changed, tool));
    }

    @Test void missingDuplicateOrMismatchedToolIdentityFailsClosed() throws Exception {
        var tool = CorpusSyntheticFixtures.TOOL;
        var c = sample(tool);
        var reviewedRevision = tool.implementationRevision();
        assertThrows(AssertionError.class, () -> CompletenessBaseline.withReviewedRevision(new byte[0], tool, reviewedRevision));
        assertThrows(AssertionError.class, () -> CompletenessBaseline.withReviewedRevision(c.reportBytes(),
                CorpusPrerequisites.tool("3".repeat(40)), reviewedRevision));
        var bytes = c.reportBytes();
        var duplicate = new byte[bytes.length * 2];
        System.arraycopy(bytes, 0, duplicate, 0, bytes.length);
        System.arraycopy(bytes, 0, duplicate, bytes.length, bytes.length);
        assertThrows(AssertionError.class, () -> CompletenessBaseline.withReviewedRevision(duplicate, tool, reviewedRevision));
        var nextVersion = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.1", new GitRevision("3".repeat(40)));
        var changed = sample(nextVersion);
        assertThrows(AssertionError.class, () -> CompletenessBaseline.verify(reviewed(c, tool), changed, nextVersion));
    }

    @Test void inventoryManifestAndIncompleteAccountingCannotPass() throws Exception {
        var tool = CorpusSyntheticFixtures.TOOL;
        var c = sample(tool);
        var reviewed = reviewed(c, tool);
        assertThrows(AssertionError.class, () -> CompletenessBaseline.verify(reviewed,
                copy(c, "unreviewed", c.manifestSha256(), true, c.reportBytes()), tool));
        assertThrows(AssertionError.class, () -> CompletenessBaseline.verify(reviewed,
                copy(c, c.id(), "0".repeat(64), true, c.reportBytes()), tool));
        assertThrows(AssertionError.class, () -> CompletenessBaseline.verify(reviewed,
                copy(c, c.id(), c.manifestSha256(), false, c.reportBytes()), tool));
        var manifest = CorpusSyntheticFixtures.write(root, "root.zil", Map.of("root.zil", "<SYNTHETIC>"));
        assertThrows(AssertionError.class, () -> CompletenessBaseline.requireReviewedManifest(
                CompletenessBaseline.loadReviewed(), manifest));
    }

    @Test void verificationScopeRejectsUnreviewedInventoriesAndAdditionalInputs() {
        CompletenessBaselineIT.requireReviewedScope("zork1", key -> null);
        assertThrows(IllegalArgumentException.class, () -> CompletenessBaselineIT.requireReviewedScope("trilogy", key -> null));
        assertThrows(IllegalArgumentException.class, () -> CompletenessBaselineIT.requireReviewedScope("zork2", key -> null));
        assertThrows(IllegalArgumentException.class, () -> CompletenessBaselineIT.requireReviewedScope("zork1",
                key -> key.equals("zork.completeness.zork3.manifest") ? "unreviewed.json" : null));
    }
}
