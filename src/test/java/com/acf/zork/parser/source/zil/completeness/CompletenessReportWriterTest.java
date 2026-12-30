package com.acf.zork.parser.source.zil.completeness;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CompletenessReportWriterTest {
    @TempDir Path root;
    private final CompletenessReportWriter writer = new CompletenessReportWriter();

    private CompletenessAssessment report(String text) throws Exception {
        var input = RecognitionFixtures.success(root, text);
        return new CompletenessAssessor().assess(input, new UnsupportedConstructRecognizer().recognize(input));
    }

    @Test void canonicalJsonIsStableVersionedAndMetadataOnly() throws Exception {
        var assessment = report("<OBJECT UNIQUE-SYMBOL (CALIBRATION \"PRIVATE-MARKER\" )>");
        byte[] bytes = writer.write(assessment);
        assertArrayEquals(bytes, writer.write(assessment));
        var json = JsonMapper.builder().build().readTree(bytes);
        assertEquals(1, json.get("schemaVersion").intValue());
        assertEquals("1.0.0", json.get("coverageProfile").get("version").stringValue());
        assertEquals("COMPLETE", json.get("executionStatus").stringValue());
        assertEquals("PARTIAL", json.get("coverageStatus").stringValue());
        assertEquals(9, json.get("categoryAccounting").size());
        assertEquals(assessment.inventory().obligations().size(), json.get("obligations").size());
        assertEquals(1, json.get("summary").get("recognizedUnsupported").longValue());
        var text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.endsWith("\n"));
        assertFalse(text.contains("\r"));
        assertFalse(text.contains("UNIQUE-SYMBOL"));
        assertFalse(text.contains("PRIVATE-MARKER"));
        assertFalse(text.contains(root.toString()));
        assertFalse(text.contains("sourceNode"));
    }

    @Test void exactEncodedByteLimitFailsAtomicallyAndWriterRemainsReusable() throws Exception {
        var assessment = report("<MYSTERY>");
        var expected = writer.write(assessment);
        assertArrayEquals(expected, writer.write(assessment, new CompletenessLimits(1000, 1000, expected.length)));
        assertThrows(CompletenessReportWriter.ReportLimitExceededException.class,
                () -> writer.write(assessment, new CompletenessLimits(1000, 1000, expected.length - 1)));
        assertThrows(CompletenessReportWriter.ReportLimitExceededException.class,
                () -> writer.write(assessment, new CompletenessLimits(1000, 1000, 0)));
        assertArrayEquals(expected, writer.write(assessment));
    }

    @Test void reportCountersConserveCategoryAndDocumentTotals() throws Exception {
        var assessment = report("<OBJECT SENSOR (CALIBRATION 42)> ;%%X");
        var json = JsonMapper.builder().build().readTree(writer.write(assessment));
        long categories = 0, documents = 0;
        for (var category : json.get("categoryAccounting")) categories += category.get("inventoried").longValue();
        for (var document : json.get("documentAccounting")) documents += document.get("inventoried").longValue();
        var total = json.get("summary").get("inventoried").longValue();
        assertEquals(total, categories);
        assertEquals(total, documents);
        assertEquals(total, json.get("summary").get("classified").longValue()
                + json.get("summary").get("evidenceGaps").longValue() + json.get("summary").get("pending").longValue());
    }

    @Test void diagnosticReferencesUseCanonicalIndicesAndNotMessages() throws Exception {
        var assessment = report("<OBJECT SENSOR (IN PRIVATE-MISSING)>");
        var json = JsonMapper.builder().build().readTree(writer.write(assessment));
        assertTrue(json.get("upstreamDiagnostics").size() > 0);
        boolean linked = false;
        for (var o : json.get("obligations")) {
            for (var e : o.get("evidence")) {
                for (var ref : e.get("diagnosticReferences")) {
                    assertTrue(ref.intValue() >= 0 && ref.intValue() < json.get("upstreamDiagnostics").size());
                    linked = true;
                }
            }
        }
        assertTrue(linked);
        assertFalse(new String(writer.write(assessment), StandardCharsets.UTF_8).contains("PRIVATE-MISSING"));
    }

    @Test void incompleteAssessmentRetainsStatusAndUnestablishedProof() throws Exception {
        var input = RecognitionFixtures.success(root, "<MYSTERY>");
        var assessment = new CompletenessAssessor().assess(input, new UnsupportedConstructRecognizer().recognize(input),
                new CompletenessLimits(0, 100, 100));
        var json = JsonMapper.builder().build().readTree(writer.write(assessment));
        assertEquals("INCOMPLETE", json.get("executionStatus").stringValue());
        assertEquals("UNDETERMINED", json.get("coverageStatus").stringValue());
        assertEquals(1, json.get("summary").get("unclassified").longValue());
        for (var category : json.get("categoryAccounting")) assertFalse(category.get("exhaustive").booleanValue());
    }

    @Test void pendingInventoryIsNotMisrepresentedAsClassified() {
        var assessment = CoverageFixtures.assessment(CoverageFixtures.SCOPE,
                CoverageFixtures.inventory(List.of(CoverageFixtures.FORM, CoverageFixtures.REF), false),
                List.of(CoverageFixtures.classified(CoverageFixtures.FORM, ConstructDisposition.SUPPORTED)),
                AssessmentExecutionStatus.INCOMPLETE, LanguageCoverageStatus.UNDETERMINED);
        var json = JsonMapper.builder().build().readTree(writer.write(assessment));
        assertEquals(1, json.get("summary").get("pending").longValue());
        assertEquals("PENDING", json.get("obligations").get(1).get("outcome").stringValue());
    }

    @Test void immutableLimitsAndSummaryRejectInvalidCounts() {
        assertThrows(IllegalArgumentException.class, () -> new CompletenessLimits(-1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new CompletenessLimits(1, -1, 1));
        assertThrows(IllegalArgumentException.class, () -> new CompletenessLimits(1, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> new CompletenessSummary(2, 1, 0, 0, 0, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new CompletenessSummary(1, 2, 0, 0, 0, 0, 0, 0));
    }
}
