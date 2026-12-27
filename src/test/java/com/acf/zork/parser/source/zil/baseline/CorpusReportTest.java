package com.acf.zork.parser.source.zil.baseline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;

class CorpusReportTest {
    @Test
    void aggregatesAreDerivedAndInventoryCanonical(@TempDir Path root) throws Exception {
        var original = CorpusSyntheticFixtures.report(root, Map.of("a.zil", "[ [", "b.zil", "A"));
        var reversed = new ArrayList<>(original.files());
        Collections.reverse(reversed);
        var report = new CorpusReport(original.manifest(), original.tool(), original.manifestSha256(), reversed);
        reversed.clear();
        assertEquals(original, report);
        assertEquals(2, report.files().size());
        assertEquals(1, report.acceptedFiles());
        assertEquals(1, report.rejectedFiles());
        assertEquals(4, report.rawBytes());
        assertEquals(4, report.decodedUtf16Length());
        assertEquals(5, report.tokensIncludingEof());
        assertEquals(2, report.diagnostics().count());
        assertThrows(UnsupportedOperationException.class, () -> report.files().clear());
        assertThrows(UnsupportedOperationException.class, () -> report.files().getFirst().diagnostics().clear());
        assertThrows(IllegalArgumentException.class, () -> new CorpusReport(report.manifest(), report.tool(),
                report.manifestSha256(), List.of(report.files().getFirst())));
        assertThrows(IllegalArgumentException.class, () -> new CorpusReport(report.manifest(), report.tool(),
                report.manifestSha256(), List.of(report.files().getFirst(), report.files().getFirst())));
    }

    @Test
    void fileCountsAndDocumentAcceptanceCannotContradictFindings(@TempDir Path root) throws Exception {
        var report = CorpusSyntheticFixtures.report(root, Map.of("a.zil", "["));
        var file = report.files().getFirst();
        var findings = new ArrayList<>(file.diagnostics());
        var copy = new CorpusFileReport(file.entry(), file.decodedUtf16Length(), file.tokensIncludingEof(),
                OptionalInt.empty(), findings);
        findings.clear();
        assertEquals(file, copy);
        assertThrows(IllegalArgumentException.class, () -> new CorpusFileReport(file.entry(), 1, 2,
                OptionalInt.of(1), file.diagnostics()));
        assertThrows(IllegalArgumentException.class, () -> new CorpusFileReport(file.entry(), 1, 2,
                OptionalInt.empty(), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CorpusFileReport(file.entry(), 1, 0,
                OptionalInt.empty(), file.diagnostics()));
    }

    @Test
    void canonicalJsonIsMetadataOnlyAndConsistent(@TempDir Path root) throws Exception {
        var report = CorpusSyntheticFixtures.report(root, Map.of(
                "a.zil", "<" + CorpusSyntheticFixtures.SENTINEL + "> [ [",
                "z.zil", "A"));
        var writer = new CorpusReportWriter();
        byte[] first = writer.render(report);
        assertArrayEquals(first, writer.render(report));
        assertArrayEquals(first, new CorpusReportWriter().render(report));
        var text = new String(first, StandardCharsets.UTF_8);
        assertTrue(text.endsWith("}\n"));
        assertFalse(text.contains("\r"));
        assertFalse(text.startsWith("\uFEFF"));
        assertFalse(text.contains(CorpusSyntheticFixtures.SENTINEL));
        assertFalse(text.contains(root.toString()));
        assertFalse(text.contains("\"message\""));
        assertFalse(text.contains("\"lexeme\""));
        var json = JsonMapper.builder().build().readTree(text);
        assertEquals(1, json.get("schemaVersion").intValue());
        assertEquals("COMPLETE_WITH_ERRORS", json.get("status").stringValue());
        assertEquals(report.manifestSha256().value(), json.get("manifestSha256").stringValue());
        assertEquals(report.tool().implementationRevision().value(),
                json.get("tool").get("implementationRevision").stringValue());
        var totals = json.get("totals");
        assertEquals(2, totals.get("files").intValue());
        assertEquals(1, totals.get("acceptedFiles").intValue());
        assertEquals(1, totals.get("rejectedFiles").intValue());
        assertEquals(2, totals.get("diagnosticCount").intValue());
        assertEquals(2, totals.get("byStage").get("LEXICAL").intValue());
        assertEquals(0, totals.get("byStage").get("SYNTAX").intValue());
        assertEquals(2, totals.get("bySeverity").get("ERROR").intValue());
        assertEquals(2, totals.get("byCode").get("LEXICAL").get("UNKNOWN_CHARACTER").intValue());
        var failed = json.get("files").get(0);
        assertFalse(failed.has("topLevelExpressions"));
        assertEquals(2, failed.get("diagnostics").size());
        assertEquals("UNKNOWN_CHARACTER", failed.get("diagnostics").get(0).get("code").stringValue());
        assertTrue(failed.get("diagnostics").get(0).has("primarySpan"));
        assertFalse(failed.get("diagnostics").get(0).has("relatedSpan"));
        assertEquals(1, json.get("files").get(1).get("topLevelExpressions").intValue());
        assertEquals(3, json.get("checks").get("executionPasses").intValue());
    }

    @Test
    void relatedSpanAndTiedEofOccurrencesAreSerialized(@TempDir Path root) throws Exception {
        var report = CorpusSyntheticFixtures.report(root, Map.of("a.zil", "<('"));
        var json = JsonMapper.builder().build().readTree(new String(new CorpusReportWriter().render(report),
                StandardCharsets.UTF_8));
        var diagnostics = json.get("files").get(0).get("diagnostics");
        assertEquals(3, diagnostics.size());
        for (var diagnostic : diagnostics) {
            assertEquals(3, diagnostic.get("primarySpan").get("start").get("offset").intValue());
            assertTrue(diagnostic.has("relatedSpan"));
        }
        assertEquals("MISSING_PREFIX_OPERAND", diagnostics.get(0).get("code").stringValue());
        assertEquals("MISSING_CLOSING_DELIMITER", diagnostics.get(1).get("code").stringValue());
        assertEquals("MISSING_CLOSING_DELIMITER", diagnostics.get(2).get("code").stringValue());
    }

    @Test
    void typedStructuresAndNewCodesRemainMetadataOnlyInVersionOne(@TempDir Path root) throws Exception {
        var report = CorpusSyntheticFixtures.report(root, Map.of(
                "a.zil", "#" + CorpusSyntheticFixtures.SENTINEL + " 42 #T (A)",
                "b.zil", "#", "c.zil", "#T"));
        var writer = new CorpusReportWriter();
        byte[] bytes = writer.render(report);
        assertArrayEquals(bytes, writer.render(report));
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertFalse(text.contains(CorpusSyntheticFixtures.SENTINEL));
        var json = JsonMapper.builder().build().readTree(text);
        assertEquals(1, json.get("schemaVersion").intValue());
        var totals = json.get("totals");
        assertEquals(1, totals.get("acceptedFiles").intValue());
        assertEquals(2, totals.get("rejectedFiles").intValue());
        assertEquals(2, totals.get("diagnosticCount").intValue());
        var codes = totals.get("byCode").get("SYNTAX");
        assertEquals(1, codes.get("MISSING_TYPE_DESIGNATOR").intValue());
        assertEquals(1, codes.get("MISSING_TYPED_OPERAND").intValue());
        assertEquals(0, codes.get("UNSUPPORTED_SYNTAX").intValue());
        var files = json.get("files");
        assertEquals(2, files.get(0).get("topLevelExpressions").intValue());
        assertFalse(files.get(1).has("topLevelExpressions"));
        assertFalse(files.get(2).has("topLevelExpressions"));
        assertEquals("MISSING_TYPE_DESIGNATOR", files.get(1).get("diagnostics").get(0).get("code").stringValue());
        assertEquals("MISSING_TYPED_OPERAND", files.get(2).get("diagnostics").get(0).get("code").stringValue());
        assertTrue(files.get(1).get("diagnostics").get(0).has("relatedSpan"));
        assertTrue(files.get(2).get("diagnostics").get(0).has("relatedSpan"));
    }

    @Test
    void preparationRemovesStaleCompletionAndPublicationIsExact(@TempDir Path root) throws Exception {
        var resultDir = Files.createDirectory(root.resolve("results"));
        var writer = new CorpusReportWriter();
        var stale = Files.writeString(resultDir.resolve(CorpusReportWriter.FILE_NAME), "stale");
        Path destination = writer.prepare(resultDir);
        assertEquals(stale, destination);
        assertFalse(Files.exists(destination));
        var report = CorpusSyntheticFixtures.report(Files.createDirectory(root.resolve("source")),
                Map.of("a.zil", "A"));
        writer.publish(destination, report);
        assertArrayEquals(writer.render(report), Files.readAllBytes(destination));
        try (var paths = Files.list(resultDir)) {
            assertEquals(List.of(destination), paths.toList());
        }
    }

    @Test
    void failedPublicationCleansTemporaryFile(@TempDir Path root) throws Exception {
        var writer = new CorpusReportWriter();
        var destination = writer.prepare(Files.createDirectory(root.resolve("results")));
        Files.createDirectory(destination);
        Files.writeString(destination.resolve("blocker"), "not a completion marker");
        var report = CorpusSyntheticFixtures.report(Files.createDirectory(root.resolve("source")),
                Map.of("a.zil", "A"));
        assertThrows(java.io.IOException.class, () -> writer.publish(destination, report));
        assertFalse(Files.isRegularFile(destination));
        try (var paths = Files.list(destination.getParent())) {
            assertEquals(List.of(destination), paths.toList());
        }
    }

    @Test
    void verificationFailureAfterPreparationLeavesNoCompletion(@TempDir Path root) throws Exception {
        var writer = new CorpusReportWriter();
        var directory = Files.createDirectory(root.resolve("results"));
        Files.writeString(directory.resolve(CorpusReportWriter.FILE_NAME), "stale");
        var target = writer.prepare(directory);
        var manifest = CorpusSyntheticFixtures.write(root, "a.zil", Map.of("a.zil", "A"));
        Files.delete(root.resolve("a.zil"));
        assertThrows(AssertionError.class, () -> CorpusPrerequisites.characterize(root, manifest,
                source -> new CorpusRunner().run(source, CorpusSyntheticFixtures.TOOL)));
        assertFalse(Files.exists(target));
    }
}
