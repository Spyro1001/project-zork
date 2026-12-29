package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import com.acf.zork.parser.source.zil.semantic.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static com.acf.zork.parser.source.zil.baseline.CorpusSyntheticFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SemanticCorpusReportTest {
    @TempDir Path root;

    private static tools.jackson.databind.JsonNode json(byte[] bytes) {
        return JsonMapper.builder().build().readTree(new String(bytes, StandardCharsets.UTF_8));
    }

    @Test void syntheticMetadataHasExpectedCountsAndNoSourceSpelling() throws Exception {
        var source = snapshot(root, Map.of("a.zil",
                "<OBJECT " + SENTINEL + " (DESC \"" + SENTINEL + "\") (ACTION F) (ACTION M) (ACTION G) (ACTION <COMPUTE>)> "
                        + "<ROUTINE F ()> <ROUTINE G ()> <ROUTINE G ()>"));
        var report = SemanticCorpusReport.characterize(source, TOOL);
        assertEquals(SemanticCorpusReport.Status.COMPLETE, report.status());
        var bytes = report.reportBytes(TOOL);
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertFalse(text.contains(SENTINEL));
        assertFalse(text.contains("\r"));
        assertTrue(text.endsWith("\n"));
        assertFalse(text.contains("No eligible declaration"));
        var output = json(bytes);
        assertEquals("COMPLETE", output.get("status").asString());
        assertEquals("1".repeat(40), output.get("importerRevision").asString());
        assertEquals(HistoricalBaseline.sha256(report.baselineBytes()), output.get("baselineSha256").asString());
        assertTrue(output.get("occurrenceMetadataSha256").asString().matches("[0-9a-f]{64}"));
        var counts = output.get("counts");
        assertEquals(4, counts.get("declarations").intValue());
        assertEquals(3, counts.get("symbolKeys").intValue());
        assertEquals(4, counts.get("indexedOccurrences").intValue());
        assertEquals(5, counts.get("properties").intValue());
        assertEquals(5, counts.get("expressions").intValue());
        assertEquals(4, counts.get("references").intValue());
        for (var disposition : new String[]{"RESOLVED", "UNRESOLVED", "AMBIGUOUS", "REVIEW_REQUIRED"}) {
            assertEquals(1, counts.get("reference.disposition." + disposition).intValue());
        }
        assertEquals(5, output.get("diagnostics").size());
        for (var finding : output.get("diagnostics")) {
            assertFalse(finding.has("message"));
            assertFalse(finding.has("target"));
            assertTrue(finding.has("startOffset"));
        }
        assertArrayEquals(bytes, SemanticCorpusReport.characterize(source, TOOL).reportBytes(TOOL));
        var otherRevision = CorpusPrerequisites.tool("3".repeat(40));
        assertArrayEquals(report.baselineBytes(), SemanticCorpusReport.characterize(source, otherRevision).baselineBytes());
    }

    @Test void stableOccurrenceFingerprintDetectsChangedBindingEvenWithUnchangedCounts() throws Exception {
        String a = "<OBJECT SENSOR (ACTION AA) (ACTION BB)> <ROUTINE AA ()> <ROUTINE BB ()>";
        String b = "<OBJECT SENSOR (ACTION BB) (ACTION AA)> <ROUTINE AA ()> <ROUTINE BB ()>";
        var first = json(SemanticCorpusReport.characterize(snapshot(root.resolve("a"), Map.of("a.zil", a)), TOOL).baselineBytes());
        var second = json(SemanticCorpusReport.characterize(snapshot(root.resolve("b"), Map.of("a.zil", b)), TOOL).baselineBytes());
        assertEquals(first.get("counts"), second.get("counts"));
        assertNotEquals(first.get("occurrenceMetadataSha256"), second.get("occurrenceMetadataSha256"));
    }

    @Test void includeFailureIsNotSemanticSuccessAndDoesNotPublishPartialCounts() throws Exception {
        var source = snapshot(root, Map.of("a.zil", "<INSERT-FILE \"missing\">"));
        var report = SemanticCorpusReport.characterize(source, TOOL);
        assertEquals(SemanticCorpusReport.Status.INCLUDE_REJECTED, report.status());
        var data = json(report.baselineBytes());
        assertFalse(data.get("counts").has("declarations"));
        assertFalse(data.has("occurrenceMetadataSha256"));
        assertEquals("INCLUDE_TARGET_NOT_FOUND", data.get("diagnostics").get(0).get("code").asString());
    }

    @Test void semanticShapeFailureAndBudgetFailureNeverPublishPartialModelMetadata() throws Exception {
        var malformed = snapshot(root.resolve("bad"), Map.of("a.zil", "<OBJECT SENSOR (ACTION)>"));
        var rejected = SemanticCorpusReport.characterize(malformed, TOOL);
        assertEquals(SemanticCorpusReport.Status.SEMANTIC_REJECTED, rejected.status());
        assertEquals("INVALID_PROPERTY_DECLARATION", json(rejected.baselineBytes()).get("diagnostics").get(0).get("code").asString());

        var valid = snapshot(root.resolve("valid"), Map.of("a.zil", "<OBJECT SENSOR>"));
        var limits = new SemanticAnalysisLimits(DeclarationLimits.DEFAULT, PropertyLimits.DEFAULT,
                ReferenceLimits.DEFAULT, 0, 0);
        var exhausted = SemanticCorpusReport.characterize(valid, TOOL, limits);
        assertEquals(SemanticCorpusReport.Status.SEMANTIC_REJECTED, exhausted.status());
        var data = json(exhausted.baselineBytes());
        assertEquals("SEMANTIC_RESOURCE_LIMIT_EXCEEDED", data.get("diagnostics").get(0).get("code").asString());
        assertFalse(data.get("counts").has("symbolKeys"));
        assertFalse(data.has("occurrenceMetadataSha256"));
    }

    @Test void reviewedManifestPrerequisiteRejectsMissingDigestMismatchAndNoncanonicalEncoding() throws Exception {
        var manifest = write(root.resolve("source"), "a.zil", Map.of("a.zil", "<OBJECT SENSOR>"));
        var bytes = new SourceManifestCodec().write(manifest);
        var file = root.resolve("manifest.json");
        Files.write(file, bytes);
        assertEquals(manifest, SemanticCorpusIT.manifest(file.toString(), HistoricalBaseline.sha256(bytes)));
        assertThrows(IllegalArgumentException.class, () -> SemanticCorpusIT.manifest(file.toString(), ""));
        assertThrows(IllegalArgumentException.class, () -> SemanticCorpusIT.manifest(file.toString(), "0".repeat(64)));
        var noncanonical = (" " + new String(bytes, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
        Files.write(file, noncanonical);
        assertThrows(IllegalArgumentException.class,
                () -> SemanticCorpusIT.manifest(file.toString(), HistoricalBaseline.sha256(noncanonical)));
        assertEquals(HistoricalBaseline.loadReviewed(), SemanticCorpusIT.manifest("", ""));
    }

    @Test void reportPreparationRemovesStaleOutputAndPublicationIsByteExact() throws Exception {
        var directory = root.resolve("report");
        Files.createDirectories(directory);
        var stale = directory.resolve(SemanticCorpusIT.REPORT_NAME);
        Files.writeString(stale, "stale");
        var destination = SemanticCorpusIT.prepare(directory);
        assertEquals(stale, destination);
        assertFalse(Files.exists(destination));
        var report = SemanticCorpusReport.characterize(snapshot(root.resolve("source"), Map.of("a.zil", "")), TOOL);
        var bytes = report.reportBytes(TOOL);
        SemanticCorpusIT.publish(destination, bytes);
        assertArrayEquals(bytes, Files.readAllBytes(destination));
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count());
        }
    }
}
