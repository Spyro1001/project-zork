package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SourceProvenance;
import com.acf.zork.parser.source.zil.semantic.SemanticAnalysisResult;
import com.acf.zork.parser.source.zil.syntax.*;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.*;

import static com.acf.zork.parser.source.zil.completeness.ConstructDisposition.*;
import static org.junit.jupiter.api.Assertions.*;

/** Test-only oracle comparing canonical metadata to the accepted evidence. */
public final class PipelineReportAssertions {
    private PipelineReportAssertions() {}

    // Check the serialized projection independently against accepted values.
    // Every obligation, evidence address and diagnostic reference is checked,
    // not merely aggregate counts or byte equality.
    public static JsonNode assertProjection(CompletenessAssessment report, byte[] bytes) {
        var json = JsonMapper.builder().build().readTree(bytes);
        assertEquals(1, json.get("schemaVersion").intValue());
        assertEquals("1.0.0", json.get("coverageProfile").get("version").stringValue());
        assertEquals(report.profile().name(), json.get("coverageProfile").get("name").stringValue());
        assertEquals(report.executionStatus().name(), json.get("executionStatus").stringValue());
        assertEquals(report.coverageStatus().name(), json.get("coverageStatus").stringValue());
        assertEquals(report.executionRationale(), json.get("executionRationale").stringValue());
        var tool = report.identity().tool();
        var source = report.identity().source();
        var encodedTool = json.get("importIdentity").get("tool");
        var encodedSource = json.get("importIdentity").get("source");
        assertEquals(tool.implementationRevision().value(), encodedTool.get("implementationRevision").stringValue());
        assertEquals(tool.name(), encodedTool.get("name").stringValue());
        assertEquals(tool.version(), encodedTool.get("version").stringValue());
        assertEquals(source.sourceRevision().revision().value(), encodedSource.get("revision").stringValue());
        assertEquals(source.sourceRevision().repository(), encodedSource.get("repository").stringValue());
        assertEquals(source.release(), encodedSource.get("release").intValue());
        assertEquals(source.serial(), encodedSource.get("serial").stringValue());
        assertEquals(source.entryPath().value(), encodedSource.get("entryPoint").stringValue());
        assertEquals(source.encoding().name(), encodedSource.get("encoding").stringValue());
        var options = encodedSource.get("buildOptions");
        assertEquals(source.buildOptions().definitions().size(), options.size());
        source.buildOptions().definitions().forEach((key, value) -> assertEquals(value, options.get(key).stringValue()));
        assertEquals(report.scope().manifest().schemaVersion(), json.get("scope").get("manifestSchemaVersion").intValue());
        assertEquals(report.scope().established(), json.get("scope").get("established").booleanValue());
        assertEquals(report.scope().reachableDocuments().stream().map(SourcePath::value).toList(),
                strings(json.get("scope").get("reachableDocuments")));
        assertEquals(report.scope().unavailableRequiredDocuments().stream().map(SourcePath::value).toList(),
                strings(json.get("scope").get("unavailableRequiredDocuments")));
        if (report.scope().unreferencedDocuments().isPresent()) {
            assertEquals(report.scope().unreferencedDocuments().orElseThrow().stream().map(SourcePath::value).toList(),
                    strings(json.get("scope").get("unreferencedDocuments")));
        } else {
            assertTrue(json.get("scope").get("unreferencedDocuments").isNull());
        }
        var manifest = json.get("scope").get("manifest");
        assertEquals(report.scope().manifest().files().size(), manifest.size());
        for (int i = 0; i < manifest.size(); i++) {
            var file = report.scope().manifest().files().get(i);
            assertEquals(file.path().value(), manifest.get(i).get("path").stringValue());
            assertEquals(file.byteLength(), manifest.get(i).get("byteLength").longValue());
            assertEquals(file.sha256().value(), manifest.get(i).get("sha256").stringValue());
        }

        var diagnostics = json.get("upstreamDiagnostics");
        assertEquals(report.upstreamDiagnostics().size(), diagnostics.size());
        for (int i = 0; i < diagnostics.size(); i++) {
            SourceDiagnostic original = report.upstreamDiagnostics().get(i);
            var encoded = diagnostics.get(i);
            assertEquals(original.severity().name(), encoded.get("severity").stringValue());
            switch (original) {
                case Diagnostic d -> {
                    assertEquals("LEXICAL", encoded.get("stage").stringValue());
                    assertEquals(d.code().name(), encoded.get("code").stringValue());
                }
                case SyntaxDiagnostic d -> {
                    assertEquals("STRUCTURAL", encoded.get("stage").stringValue());
                    assertEquals(d.code().name(), encoded.get("code").stringValue());
                }
                case IncludeDiagnostic d -> {
                    assertEquals("DEPENDENCY", encoded.get("stage").stringValue());
                    assertEquals(d.code().name(), encoded.get("code").stringValue());
                    if (d.missingTarget().isPresent()) {
                        assertEquals(d.missingTarget().orElseThrow().value(), encoded.get("missingTarget").stringValue());
                    } else assertEquals(null, encoded.get("missingTarget"));
                }
                case SemanticDiagnostic d -> {
                    assertEquals("STATIC_SEMANTIC", encoded.get("stage").stringValue());
                    assertEquals(d.code().name(), encoded.get("code").stringValue());
                }
                default -> throw new AssertionError("Unknown upstream diagnostic");
            }
            assertSpan(original.span(), encoded);
            assertEquals(null, encoded.get("message"));
        }

        var obligations = json.get("obligations");
        assertEquals(report.inventory().obligations().size(), obligations.size());
        Map<CoverageObligationId, ObligationOutcome> byId = new HashMap<>();
        report.outcomes().forEach(o -> byId.put(o.id(), o));
        for (int i = 0; i < obligations.size(); i++) {
            var id = report.inventory().obligations().get(i);
            var encoded = obligations.get(i);
            assertEquals(id.kind().contractId(), encoded.get("kind").stringValue());
            assertEquals(id.role(), encoded.get("role").stringValue());
            assertLocation(id.location(), encoded.get("location"));
            var outcome = byId.get(id);
            if (outcome == null) {
                assertEquals("PENDING", encoded.get("outcome").stringValue());
                continue;
            }
            assertEquals(outcome.rationale(), encoded.get("rationale").stringValue());
            if (outcome instanceof ObligationOutcome.Classified classified) {
                assertEquals("CLASSIFIED", encoded.get("outcome").stringValue());
                assertEquals(classified.disposition().name(), encoded.get("disposition").stringValue());
                if (classified.exclusion().isPresent()) {
                    assertEquals(classified.exclusion().orElseThrow().name(), encoded.get("exclusion").stringValue());
                } else assertEquals(null, encoded.get("exclusion"));
            } else {
                assertEquals("EVIDENCE_GAP", encoded.get("outcome").stringValue());
                assertEquals(null, encoded.get("disposition"));
            }
            var evidence = encoded.get("evidence");
            assertEquals(outcome.evidence().size(), evidence.size());
            for (int j = 0; j < evidence.size(); j++) {
                assertEvidence(outcome.evidence().get(j), evidence.get(j), report.upstreamDiagnostics());
            }
        }
        var categories = json.get("categoryAccounting");
        assertEquals(9, categories.size());
        for (int i = 0; i < categories.size(); i++) {
            var kind = CoverageObligationKind.values()[i];
            var category = categories.get(i);
            assertEquals(kind.contractId(), category.get("kind").stringValue());
            var proof = report.inventory().exhaustiveCategories().stream().filter(p -> p.kind() == kind).findFirst();
            assertEquals(proof.isPresent(), category.get("exhaustive").booleanValue());
            if (proof.isPresent()) assertEvidence(proof.orElseThrow().evidence(), category.get("proof"), report.upstreamDiagnostics());
            else assertEquals(null, category.get("proof"));
            assertCounts(report.inventory().obligations().stream().filter(id -> id.kind() == kind).toList(), byId, category);
        }
        var documentRows = json.get("documentAccounting");
        var paths = new HashSet<Optional<SourcePath>>();
        for (var row : documentRows) {
            var path = row.get("path").isNull() ? Optional.<SourcePath>empty()
                    : Optional.of(new SourcePath(row.get("path").stringValue()));
            assertTrue(paths.add(path));
            assertCounts(report.inventory().obligations().stream().filter(id -> id.location().sourcePath().equals(path)).toList(), byId, row);
        }
        var expectedPaths = new HashSet<Optional<SourcePath>>();
        report.scope().reachableDocuments().forEach(p -> expectedPaths.add(Optional.of(p)));
        report.inventory().obligations().forEach(id -> expectedPaths.add(id.location().sourcePath()));
        assertEquals(expectedPaths, paths);
        assertCounts(report.inventory().obligations(), byId, json.get("summary"));
        assertEquals(diagnostics.size(), json.get("summary").get("upstreamDiagnostics").intValue());
        assertEquals((byte) '\n', bytes[bytes.length - 1]);
        return json;
    }

    private static List<String> strings(JsonNode array) {
        var result = new ArrayList<String>();
        for (var node : array) result.add(node.stringValue());
        return result;
    }

    private static void assertCounts(List<CoverageObligationId> ids, Map<CoverageObligationId, ObligationOutcome> byId,
                                     JsonNode row) {
        var counts = new EnumMap<ConstructDisposition, Long>(ConstructDisposition.class);
        long pending = 0, gaps = 0;
        for (var id : ids) {
            var outcome = byId.get(id);
            if (outcome == null) pending++;
            else if (outcome instanceof ObligationOutcome.Classified c) counts.merge(c.disposition(), 1L, Long::sum);
            else gaps++;
        }
        assertEquals(ids.size(), row.get("inventoried").longValue());
        assertEquals(ids.size() - pending - gaps, row.get("classified").longValue());
        assertEquals(pending, row.get("pending").longValue());
        assertEquals(gaps, row.get("evidenceGaps").longValue());
        assertEquals(counts.getOrDefault(SUPPORTED, 0L).longValue(), row.get("supported").longValue());
        assertEquals(counts.getOrDefault(RECOGNIZED_UNSUPPORTED, 0L).longValue(), row.get("recognizedUnsupported").longValue());
        assertEquals(counts.getOrDefault(UNCLASSIFIED, 0L).longValue(), row.get("unclassified").longValue());
        assertEquals(counts.getOrDefault(OUT_OF_SCOPE, 0L).longValue(), row.get("outOfScope").longValue());
        assertEquals(counts.getOrDefault(SUPPRESSED, 0L).longValue(), row.get("suppressed").longValue());
    }

    private static void assertEvidence(CoverageEvidence evidence, JsonNode json, List<SourceDiagnostic> diagnostics) {
        assertEquals(evidence.stage().name(), json.get("stage").stringValue());
        assertEquals(evidence.ruleId(), json.get("ruleId").stringValue());
        assertEquals(evidence.context(), json.get("context").stringValue());
        assertEquals(evidence.observation(), json.get("observation").stringValue());
        assertLocation(evidence.location(), json.get("location"));
        if (evidence.declaration().isPresent()) {
            assertProvenance(evidence.declaration().orElseThrow().provenance(), json.get("declarationLocation"));
        } else assertEquals(null, json.get("declarationLocation"));
        if (evidence.semanticEvidence().isPresent()) {
            String anchor = switch (evidence.semanticEvidence().orElseThrow()) {
                case SemanticEvidence.Declaration ignored -> "DECLARATION";
                case SemanticEvidence.Property ignored -> "PROPERTY";
                case SemanticEvidence.Expression ignored -> "EXPRESSION";
                case SemanticEvidence.ReferenceSite ignored -> "REFERENCE_SITE";
                case SemanticEvidence.AnalyzedReference ignored -> "ANALYZED_REFERENCE";
            };
            assertEquals(anchor, json.get("semanticAnchor").stringValue());
        } else assertEquals(null, json.get("semanticAnchor"));
        var references = json.get("diagnosticReferences");
        var expected = new ArrayList<Integer>();
        for (int i = 0; i < diagnostics.size(); i++) {
            if (evidence.diagnostics().contains(diagnostics.get(i))) expected.add(i);
        }
        var actual = new ArrayList<Integer>();
        for (var ref : references) actual.add(ref.intValue());
        assertEquals(expected, actual);
    }

    private static void assertLocation(CoverageLocation location, JsonNode json) {
        if (location instanceof CoverageLocation.SourceOccurrenceLocation occurrence) {
            assertEquals("OCCURRENCE", json.get("type").stringValue());
            assertProvenance(occurrence.provenance(), json);
        } else {
            var prerequisite = (CoverageLocation.PrerequisiteLocation) location;
            assertEquals("PREREQUISITE", json.get("type").stringValue());
            assertEquals(prerequisite.stage().name(), json.get("stage").stringValue());
            assertEquals(prerequisite.spanUnavailableReason(), json.get("spanUnavailableReason").stringValue());
            if (prerequisite.sourcePath().isPresent()) {
                assertEquals(prerequisite.sourcePath().orElseThrow().value(), json.get("path").stringValue());
            } else assertTrue(json.get("path").isNull());
            assertEquals(null, json.get("start"));
            assertEquals(null, json.get("end"));
        }
    }

    private static void assertProvenance(SourceProvenance provenance, JsonNode json) {
        assertEquals(provenance.expressionIndex(), json.get("expressionIndex").intValue());
        assertSpan(provenance.span(), json);
    }

    private static void assertSpan(SourceSpan span, JsonNode json) {
        assertEquals(span.sourcePath().value(), json.get("path").stringValue());
        assertPosition(span.start(), json.get("start"));
        assertPosition(span.end(), json.get("end"));
    }

    private static void assertPosition(SourcePosition position, JsonNode json) {
        assertEquals(position.offset(), json.get("offset").intValue());
        assertEquals(position.line(), json.get("line").intValue());
        assertEquals(position.column(), json.get("column").intValue());
    }

    // Independent generic AST walk only for verifying original provenance;
    // it neither classifies constructs nor derives expected inventory membership.
    public static void assertOriginalOccurrences(SemanticAnalysisResult input, CompletenessAssessment report) {
        var spans = new HashSet<SourceProvenance>();
        for (var doc : input.source().documents()) {
            var expressions = doc.document().expressions();
            for (int index = 0; index < expressions.size(); index++) {
                var nodes = new ArrayDeque<SyntaxNode>();
                nodes.push(expressions.get(index));
                while (!nodes.isEmpty()) {
                    var node = nodes.pop();
                    spans.add(SourceProvenance.of(index, node));
                    switch (node) {
                        case CompoundNode compound -> nodes.addAll(compound.children());
                        case PrefixNode prefix -> nodes.push(prefix.operand());
                        case TypedNode typed -> nodes.push(typed.operand());
                        case AtomNode ignored -> { }
                    }
                }
            }
        }
        assertEquals(report.inventory().obligations().size(), new HashSet<>(report.inventory().obligations()).size());
        for (var id : report.inventory().obligations()) {
            if (id.location() instanceof CoverageLocation.SourceOccurrenceLocation original) {
                assertTrue(spans.contains(original.provenance()), id.toString());
            }
        }
        for (var outcome : report.outcomes()) {
            for (var evidence : outcome.evidence()) {
                assertEquals(input.identity(), evidence.identity());
                assertSame(input.manifest(), evidence.manifest());
                if (evidence.location() instanceof CoverageLocation.SourceOccurrenceLocation original) {
                    assertTrue(spans.contains(original.provenance()), evidence.location().toString());
                }
                for (var diagnostic : evidence.diagnostics()) {
                    assertTrue(input.diagnostics().stream().anyMatch(d -> d == diagnostic));
                }
            }
        }
    }

}
