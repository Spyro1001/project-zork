package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import com.acf.zork.parser.source.zil.completeness.AssessmentExecutionStatus;
import com.acf.zork.parser.source.zil.completeness.LanguageCoverageStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.acf.zork.parser.source.zil.baseline.CompletenessCorpusIT.Inventory.*;
import static org.junit.jupiter.api.Assertions.*;

/** Ordinary tests exercise the harness with independently authored source only. */
class CompletenessCorpusReportTest {
    @TempDir Path root;

    private CompletenessCorpusReport.Candidate run(String id, Path directory, String text) throws Exception {
        var manifest = CorpusSyntheticFixtures.write(directory, "root.zil", Map.of("root.zil", text));
        return CompletenessCorpusReport.characterize(id, directory, manifest, CorpusSyntheticFixtures.TOOL);
    }

    @Test void repeatAcrossIndependentCheckoutLocations() throws Exception {
        var text = "<MYSTERY-SYNTHETIC> <OBJECT SYNTHETIC_PRIVATE_SPELLING (CALIBRATION 42)>";
        var a = run("sample", root.resolve("a"), text);
        var b = run("sample", root.resolve("b"), text);
        assertTrue(a.accounted());
        assertEquals(LanguageCoverageStatus.PARTIAL, a.coverage());
        assertTrue(a.counts().unclassified() > 0);
        assertTrue(a.counts().recognizedUnsupported() > 0);
        assertArrayEquals(a.reportBytes(), b.reportBytes());
        assertArrayEquals(CompletenessCorpusReport.index(List.of(a)), CompletenessCorpusReport.index(List.of(b)));
        var encoded = new String(a.reportBytes(), StandardCharsets.UTF_8);
        assertFalse(encoded.contains(CorpusSyntheticFixtures.SENTINEL));
        assertFalse(encoded.contains(root.toString()));
    }

    @Test void indexConservesDistinctCorporaAndIsOrderIndependent() throws Exception {
        var a = run("one", root.resolve("a"), "<MYSTERY-SYNTHETIC>");
        var b = run("two", root.resolve("b"), "<OBJECT INSTRUMENT (CALIBRATION 42)>");
        assertNotEquals(a.manifestSha256(), b.manifestSha256());
        assertNotEquals(a.sha256(), b.sha256());
        var bytes = CompletenessCorpusReport.index(List.of(b, a));
        assertArrayEquals(bytes, CompletenessCorpusReport.index(List.of(a, b)));
        var json = JsonMapper.builder().build().readTree(bytes);
        assertEquals("UNREVIEWED_CANDIDATE", json.get("reviewState").stringValue());
        assertEquals(2, json.get("corpusCount").intValue());
        assertTrue(json.get("allRequestedInventoriesAccounted").booleanValue());
        var corpora = json.get("corpora");
        assertEquals("one", corpora.get(0).get("id").stringValue());
        assertEquals(a.sha256(), corpora.get(0).get("reportSha256").stringValue());
        assertEquals("two", corpora.get(1).get("id").stringValue());
        assertEquals(b.sha256(), corpora.get(1).get("reportSha256").stringValue());
        for (var field : List.of("inventoried", "classified", "supported", "recognizedUnsupported",
                "unclassified", "outOfScope", "suppressed", "evidenceGaps", "pending", "upstreamDiagnostics")) {
            assertEquals(corpora.get(0).get("summary").get(field).longValue()
                    + corpora.get(1).get("summary").get(field).longValue(),
                    json.get("summary").get(field).longValue());
        }
        assertThrows(IllegalArgumentException.class, () -> CompletenessCorpusReport.index(List.of(a, a)));
        assertThrows(IllegalArgumentException.class, () -> CompletenessCorpusReport.index(List.of()));
    }

    @Test void incompleteDependencyRetainsEvidenceButCannotPassAccountingGate() throws Exception {
        var result = run("sample", root, "<INSERT-FILE \"missing\">");
        assertEquals(AssessmentExecutionStatus.INCOMPLETE, result.execution());
        assertEquals(LanguageCoverageStatus.UNDETERMINED, result.coverage());
        assertFalse(result.accounted());
        assertTrue(result.upstreamDiagnostics() > 0);
        var index = JsonMapper.builder().build().readTree(CompletenessCorpusReport.index(List.of(result)));
        assertFalse(index.get("allRequestedInventoriesAccounted").booleanValue());
    }

    @Test void invalidSourceBytesFailBeforeCharacterization() throws Exception {
        var manifest = CorpusSyntheticFixtures.write(root, "root.zil", Map.of("root.zil", "<MYSTERY-SYNTHETIC>"));
        Files.writeString(root.resolve("root.zil"), "<DIFFERENT>");
        assertThrows(AssertionError.class, () -> CompletenessCorpusReport.characterize(
                "sample", root, manifest, CorpusSyntheticFixtures.TOOL));
    }

    @Test void explicitTrilogyScopeRequiresIndependentlyPinnedAdditionalManifests() throws Exception {
        assertEquals(List.of(ZORK1), CompletenessCorpusIT.Inventory.select("zork1"));
        assertEquals(List.of(ZORK1, ZORK2, ZORK3), CompletenessCorpusIT.Inventory.select("trilogy"));
        assertThrows(IllegalArgumentException.class, () -> CompletenessCorpusIT.Inventory.select("all"));
        assertThrows(IllegalArgumentException.class, () -> ZORK2.manifest("", ""));
        var synthetic = CorpusSyntheticFixtures.write(root, "root.zil", Map.of("root.zil", "42"));
        var source = synthetic.source();
        var pinned = new SourceManifest(1, new ZilParseRequest(
                new SourceRevision("https://github.com/historicalsource/zork2", new GitRevision(ZORK2.revision)),
                ZORK2.release, ZORK2.serial, source.entryPath(), source.encoding(), source.buildOptions()), synthetic.files());
        var bytes = new SourceManifestCodec().write(pinned);
        var manifest = root.resolve("manifest.json");
        Files.write(manifest, bytes);
        var digest = HistoricalBaseline.sha256(bytes);
        assertEquals(pinned, ZORK2.manifest(manifest.toString(), digest));
        assertThrows(IllegalArgumentException.class, () -> ZORK3.manifest(manifest.toString(), digest));
        assertThrows(IllegalArgumentException.class, () -> ZORK2.manifest(manifest.toString(), "0".repeat(64)));
        assertThrows(IllegalArgumentException.class, () -> ZORK2.checkPin(synthetic));
    }

    @Test void candidateCleanupAndPublicationCannotReplaceUnrelatedReviewedFile() throws Exception {
        var reviewed = root.resolve("reviewed-baseline.json");
        Files.writeString(reviewed, "independent-reviewed");
        var index = root.resolve(CompletenessCorpusIT.INDEX_NAME);
        Files.writeString(index, "stale index");
        Files.writeString(root.resolve(ZORK1.reportName()), "stale candidate");
        CompletenessCorpusIT.prepare(root);
        assertFalse(Files.exists(index));
        assertFalse(Files.exists(root.resolve(ZORK1.reportName())));
        var candidate = run("sample", root.resolve("source"), "<MYSTERY-SYNTHETIC>");
        var report = root.resolve(candidate.fileName());
        SemanticCorpusIT.publish(report, candidate.reportBytes());
        SemanticCorpusIT.publish(index, CompletenessCorpusReport.index(List.of(candidate)));
        assertArrayEquals(candidate.reportBytes(), Files.readAllBytes(report));
        assertEquals("independent-reviewed", Files.readString(reviewed));
    }
}
