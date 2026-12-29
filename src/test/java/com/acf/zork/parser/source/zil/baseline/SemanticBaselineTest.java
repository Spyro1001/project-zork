package com.acf.zork.parser.source.zil.baseline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static com.acf.zork.parser.source.zil.baseline.CorpusSyntheticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SemanticBaselineTest {
    @TempDir Path root;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Test void committedGoldenMatchesReviewedIdentityAndInventory() throws Exception {
        byte[] bytes = SemanticBaseline.loadReviewed();
        assertEquals(SemanticBaseline.SHA256, HistoricalBaseline.sha256(bytes));
        var data = JSON.readTree(new String(bytes, StandardCharsets.UTF_8));
        assertEquals(1, data.get("schemaVersion").intValue());
        assertEquals("COMPLETE", data.get("status").asString());
        assertEquals(HistoricalBaseline.MANIFEST_SHA256, data.get("manifestSha256").asString());
        assertEquals("34f335a6b2766b541c5591fcfdd502398ebf43d29edf4c8207e784c869a8ceeb",
                data.get("occurrenceMetadataSha256").asString());
        assertFalse(data.has("importerRevision"));
        assertFalse(data.has("baselineSha256"));
        var counts = data.get("counts");
        for (var expected : Map.of(
                "declarations", 947, "indexedOccurrences", 959, "symbolKeys", 957,
                "ambiguousSymbolKeys", 2, "references", 1071,
                "reference.disposition.RESOLVED", 1069, "reference.disposition.AMBIGUOUS", 2,
                "reference.disposition.UNRESOLVED", 0, "reference.disposition.REVIEW_REQUIRED", 0,
                "diagnostics", 245).entrySet()) {
            assertEquals(expected.getValue().intValue(), counts.get(expected.getKey()).intValue());
        }
        assertEquals(245, data.get("diagnostics").size());
        for (var finding : data.get("diagnostics")) {
            assertEquals("SEMANTIC", finding.get("stage").asString());
            assertEquals("WARNING", finding.get("severity").asString());
            assertEquals(8, finding.size());
            assertFalse(finding.has("message"));
            assertFalse(finding.has("target"));
        }
    }

    @Test void missingReviewedResourceFails() {
        assertThrows(IOException.class, () -> SemanticBaseline.readReviewed(null));
    }

    @Test void malformedReviewedResourceFails() {
        assertThrows(AssertionError.class, () -> SemanticBaseline.readReviewed(
                new ByteArrayInputStream("{ invalid".getBytes(StandardCharsets.UTF_8))));
    }

    @Test void incompatibleSchemaFailsEvenWithAllOtherMetadataUnchanged() throws Exception {
        String golden = new String(SemanticBaseline.loadReviewed(), StandardCharsets.UTF_8);
        String changed = golden.replace("\"schemaVersion\" : 1", "\"schemaVersion\" : 2");
        assertNotEquals(golden, changed);
        assertThrows(AssertionError.class, () -> SemanticBaseline.readReviewed(
                new ByteArrayInputStream(changed.getBytes(StandardCharsets.UTF_8))));
    }

    @Test void alteredCanonicalMetadataCannotReplaceTheGolden() throws Exception {
        String golden = new String(SemanticBaseline.loadReviewed(), StandardCharsets.UTF_8);
        String changed = golden.replace("\"declarations\" : 947", "\"declarations\" : 948");
        assertNotEquals(golden, changed);
        assertThrows(AssertionError.class, () -> SemanticBaseline.readReviewed(
                new ByteArrayInputStream(changed.getBytes(StandardCharsets.UTF_8))));
    }

    @Test void exactSyntheticBaselineMatchesRepeatedlyWithoutChangingEitherArray() throws Exception {
        var source = snapshot(root.resolve("source"), Map.of("a.zil", "<OBJECT SENSOR (ACTION F)> <ROUTINE F ()>"));
        byte[] accepted = SemanticCorpusReport.characterize(source, TOOL).baselineBytes();
        byte[] copy = accepted.clone();
        byte[] actual = SemanticCorpusReport.characterize(source, TOOL).baselineBytes();
        SemanticBaseline.verify(accepted, actual);
        SemanticBaseline.verify(accepted, actual);
        assertArrayEquals(copy, accepted);
        assertArrayEquals(copy, actual);
    }

    @Test void changedBindingFailsEvenWithEqualCounts() throws Exception {
        var a = snapshot(root.resolve("a"), Map.of("a.zil", "<OBJECT SENSOR (ACTION AA) (ACTION BB)> <ROUTINE AA ()> <ROUTINE BB ()>"));
        var b = snapshot(root.resolve("b"), Map.of("a.zil", "<OBJECT SENSOR (ACTION BB) (ACTION AA)> <ROUTINE AA ()> <ROUTINE BB ()>"));
        byte[] expected = SemanticCorpusReport.characterize(a, TOOL).baselineBytes();
        byte[] actual = SemanticCorpusReport.characterize(b, TOOL).baselineBytes();
        var first = JSON.readTree(new String(expected, StandardCharsets.UTF_8));
        var second = JSON.readTree(new String(actual, StandardCharsets.UTF_8));
        assertEquals(first.get("counts"), second.get("counts"));
        assertNotEquals(first.get("occurrenceMetadataSha256"), second.get("occurrenceMetadataSha256"));
        assertThrows(AssertionError.class, () -> SemanticBaseline.verify(expected, actual));
    }

    @Test void byteComparisonDetectsChangesInEachMetadataField() throws Exception {
        String expected = new String(SemanticCorpusReport.characterize(
                snapshot(root.resolve("source"), Map.of("a.zil", "<OBJECT SENSOR (ACTION UNKNOWN)>")),
                TOOL).baselineBytes(), StandardCharsets.UTF_8);
        assertTrue(expected.contains("UNRESOLVED_REFERENCE"));
        for (var change : Map.of(
                "\"declarations\" : 1", "\"declarations\" : 2",
                "\"symbolKeys\" : 1", "\"symbolKeys\" : 2",
                "UNRESOLVED_REFERENCE", "AMBIGUOUS_REFERENCE",
                "\"line\" : 1", "\"line\" : 2",
                "\"manifestSha256\" : \"", "\"manifestSha256\" : \"0",
                "\"occurrenceMetadataSha256\" : \"", "\"occurrenceMetadataSha256\" : \"0").entrySet()) {
            byte[] changed = expected.replace(change.getKey(), change.getValue()).getBytes(StandardCharsets.UTF_8);
            assertThrows(AssertionError.class, () -> SemanticBaseline.verify(expected.getBytes(StandardCharsets.UTF_8), changed));
        }
    }

    @Test void verificationManifestMustBeTheReviewedIdentity() throws Exception {
        SemanticBaseline.requireReviewedManifest(HistoricalBaseline.loadReviewed());
        var synthetic = write(root.resolve("source"), "a.zil", Map.of("a.zil", "<OBJECT SENSOR>"));
        assertThrows(AssertionError.class, () -> SemanticBaseline.requireReviewedManifest(synthetic));
    }

    @Test void onlyExplicitCharacterizationCanUseAnAlternateDigest() {
        assertEquals(SemanticBaseline.Mode.VERIFY, SemanticBaseline.Mode.parse("verify"));
        assertEquals(SemanticBaseline.Mode.CHARACTERIZE, SemanticBaseline.Mode.parse("characterize"));
        assertThrows(IllegalArgumentException.class, () -> SemanticBaseline.Mode.parse(""));
        assertThrows(IllegalArgumentException.class, () -> SemanticBaseline.Mode.parse(null));
        assertThrows(IllegalArgumentException.class, () -> SemanticBaseline.Mode.parse("typo"));
        var verify = SemanticBaseline.Mode.VERIFY;
        verify.checkDigest(null);
        verify.checkDigest("");
        verify.checkDigest(SemanticBaseline.SHA256);
        assertThrows(IllegalArgumentException.class, () -> verify.checkDigest("0".repeat(64)));
        SemanticBaseline.Mode.CHARACTERIZE.checkDigest("0".repeat(64));
        assertThrows(IllegalArgumentException.class,
                () -> SemanticBaseline.Mode.CHARACTERIZE.checkDigest("bad-digest"));
    }

    @Test void candidatePublicationAndVerificationNeverModifyTheReviewedResource() throws Exception {
        byte[] before = SemanticBaseline.loadReviewed();
        var report = SemanticCorpusReport.characterize(
                snapshot(root.resolve("source"), Map.of("a.zil", "<OBJECT SENSOR>")), TOOL);
        var destination = SemanticCorpusIT.prepare(root.resolve("candidate"));
        SemanticCorpusIT.publish(destination, report.reportBytes(TOOL));
        assertArrayEquals(report.reportBytes(TOOL), Files.readAllBytes(destination));
        assertThrows(AssertionError.class, () -> SemanticBaseline.verify(before, report.baselineBytes()));
        assertArrayEquals(before, SemanticBaseline.loadReviewed());
    }
}
