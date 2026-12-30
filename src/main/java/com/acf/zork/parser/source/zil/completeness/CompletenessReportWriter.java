package com.acf.zork.parser.source.zil.completeness;

import com.acf.zork.parser.source.diagnostic.*;
import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SemanticDiagnostic;
import com.acf.zork.parser.source.zil.semantic.SourceProvenance;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Canonical version-1 metadata-only projection of a completeness assessment.
 * No source text, ASTs, symbols, semantic value graphs, diagnostic messages or
 * target bindings are serialized. Each call either returns a complete UTF-8
 * document (with a final LF), or fails without returning a partial document.
 */
public final class CompletenessReportWriter {
    public static final int SCHEMA_VERSION = 1;
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public byte[] write(CompletenessAssessment report) {
        return write(report, CompletenessLimits.DEFAULT);
    }

    public byte[] write(CompletenessAssessment report, CompletenessLimits limits) {
        Objects.requireNonNull(report, "report");
        Objects.requireNonNull(limits, "limits");
        var output = new BoundedOutput(limits.maxReportBytes());
        try (var json = MAPPER.writer().createGenerator(new OutputStreamWriter(output, StandardCharsets.UTF_8.newEncoder()))) {
            json.writeStartObject();
            json.writeNumberProperty("schemaVersion", SCHEMA_VERSION);
            json.writeObjectPropertyStart("coverageProfile");
            json.writeStringProperty("name", report.profile().name());
            json.writeStringProperty("version", report.profile().version());
            json.writeEndObject();
            json.writeStringProperty("executionStatus", report.executionStatus().name());
            json.writeStringProperty("coverageStatus", report.coverageStatus().name());
            json.writeStringProperty("executionRationale", report.executionRationale());
            json.writeObjectPropertyStart("summary");
            summary(json, CompletenessSummary.from(report));
            json.writeNumberProperty("upstreamDiagnostics", report.upstreamDiagnostics().size());
            json.writeEndObject();
            identity(json, report);
            scope(json, report.scope());
            // Diagnostic references are stable zero-based indices into the
            // original canonical diagnostic sequence; preserve duplicate records.
            var diagnosticIndices = new DiagnosticIndices(report.upstreamDiagnostics());
            categoryAccounting(json, report, diagnosticIndices);
            documentAccounting(json, report);
            json.writeArrayPropertyStart("upstreamDiagnostics");
            for (var d : report.upstreamDiagnostics()) diagnostic(json, d);
            json.writeEndArray();

            Map<CoverageObligationId, ObligationOutcome> outcomes = new HashMap<>();
            report.outcomes().forEach(o -> outcomes.put(o.id(), o));
            json.writeArrayPropertyStart("obligations");
            for (var id : report.inventory().obligations()) {
                json.writeStartObject();
                json.writeStringProperty("kind", id.kind().contractId());
                json.writeStringProperty("role", id.role());
                json.writeObjectPropertyStart("location");
                location(json, id.location());
                json.writeEndObject();
                var outcome = outcomes.get(id);
                if (outcome == null) {
                    json.writeStringProperty("outcome", "PENDING");
                } else {
                    if (outcome instanceof ObligationOutcome.Classified c) {
                        json.writeStringProperty("outcome", "CLASSIFIED");
                        json.writeStringProperty("disposition", c.disposition().name());
                        c.exclusion().ifPresent(rule -> json.writeStringProperty("exclusion", rule.name()));
                    } else {
                        json.writeStringProperty("outcome", "EVIDENCE_GAP");
                    }
                    json.writeStringProperty("rationale", outcome.rationale());
                    json.writeArrayPropertyStart("evidence");
                    for (var item : outcome.evidence()) evidence(json, item, diagnosticIndices);
                    json.writeEndArray();
                }
                json.writeEndObject();
            }
            json.writeEndArray();
            json.writeEndObject();
            json.writeRaw('\n');
        }
        return output.bytes.toByteArray();
    }

    private static void identity(JsonGenerator json, CompletenessAssessment report) {
        var source = report.identity().source();
        var tool = report.identity().tool();
        json.writeObjectPropertyStart("importIdentity");
        json.writeObjectPropertyStart("source");
        json.writeStringProperty("repository", source.sourceRevision().repository());
        json.writeStringProperty("revision", source.sourceRevision().revision().value());
        json.writeNumberProperty("release", source.release());
        json.writeStringProperty("serial", source.serial());
        json.writeStringProperty("entryPoint", source.entryPath().value());
        json.writeStringProperty("encoding", source.encoding().name());
        json.writeObjectPropertyStart("buildOptions");
        source.buildOptions().definitions().forEach(json::writeStringProperty);
        json.writeEndObject();
        json.writeEndObject();
        json.writeObjectPropertyStart("tool");
        json.writeStringProperty("name", tool.name());
        json.writeStringProperty("version", tool.version());
        json.writeStringProperty("implementationRevision", tool.implementationRevision().value());
        json.writeEndObject();
        json.writeEndObject();
    }

    private static void scope(JsonGenerator json, CoverageScope scope) {
        json.writeObjectPropertyStart("scope");
        json.writeNumberProperty("manifestSchemaVersion", scope.manifest().schemaVersion());
        json.writeBooleanProperty("established", scope.established());
        json.writeArrayPropertyStart("manifest");
        for (var f : scope.manifest().files()) {
            json.writeStartObject();
            json.writeStringProperty("path", f.path().value());
            json.writeNumberProperty("byteLength", f.byteLength());
            json.writeStringProperty("sha256", f.sha256().value());
            json.writeEndObject();
        }
        json.writeEndArray();
        paths(json, "reachableDocuments", scope.reachableDocuments());
        if (scope.unreferencedDocuments().isPresent()) paths(json, "unreferencedDocuments", scope.unreferencedDocuments().orElseThrow());
        else json.writeNullProperty("unreferencedDocuments");
        paths(json, "unavailableRequiredDocuments", scope.unavailableRequiredDocuments());
        json.writeEndObject();
    }

    private static void paths(JsonGenerator json, String name, List<SourcePath> paths) {
        json.writeArrayPropertyStart(name);
        for (var p : paths) json.writeString(p.value());
        json.writeEndArray();
    }

    private static void summary(JsonGenerator json, CompletenessSummary counts) {
        json.writeNumberProperty("inventoried", counts.inventoried());
        json.writeNumberProperty("classified", counts.classified());
        json.writeNumberProperty("supported", counts.supported());
        json.writeNumberProperty("recognizedUnsupported", counts.recognizedUnsupported());
        json.writeNumberProperty("unclassified", counts.unclassified());
        json.writeNumberProperty("outOfScope", counts.outOfScope());
        json.writeNumberProperty("suppressed", counts.suppressed());
        json.writeNumberProperty("evidenceGaps", counts.evidenceGaps());
        json.writeNumberProperty("pending", counts.pending());
    }

    private static void categoryAccounting(JsonGenerator json, CompletenessAssessment report, DiagnosticIndices indices) {
        var proofs = new EnumMap<CoverageObligationKind, ObligationInventory.CategoryEvidence>(CoverageObligationKind.class);
        report.inventory().exhaustiveCategories().forEach(p -> proofs.put(p.kind(), p));
        json.writeArrayPropertyStart("categoryAccounting");
        for (var kind : CoverageObligationKind.values()) {
            long count = report.inventory().obligations().stream().filter(id -> id.kind() == kind).count();
            var outcomes = report.outcomes().stream().filter(o -> o.id().kind() == kind).toList();
            json.writeStartObject();
            json.writeStringProperty("kind", kind.contractId());
            json.writeBooleanProperty("exhaustive", proofs.containsKey(kind));
            summary(json, CompletenessSummary.count(count, outcomes));
            if (proofs.containsKey(kind)) {
                json.writeName("proof");
                evidence(json, proofs.get(kind).evidence(), indices);
            }
            json.writeEndObject();
        }
        json.writeEndArray();
    }

    private static void documentAccounting(JsonGenerator json, CompletenessAssessment report) {
        Map<Optional<SourcePath>, Long> counts = new LinkedHashMap<>();
        Map<Optional<SourcePath>, List<ObligationOutcome>> groups = new HashMap<>();
        report.scope().reachableDocuments().forEach(path -> counts.put(Optional.of(path), 0L));
        report.inventory().obligations().forEach(id -> counts.merge(id.location().sourcePath(), 1L, Long::sum));
        report.outcomes().forEach(o -> groups.computeIfAbsent(o.id().location().sourcePath(), ignored -> new ArrayList<>()).add(o));
        json.writeArrayPropertyStart("documentAccounting");
        counts.forEach((path, count) -> {
            json.writeStartObject();
            if (path.isPresent()) json.writeStringProperty("path", path.orElseThrow().value());
            else json.writeNullProperty("path");
            summary(json, CompletenessSummary.count(count, groups.getOrDefault(path, List.of())));
            json.writeEndObject();
        });
        json.writeEndArray();
    }

    private static void evidence(JsonGenerator json, CoverageEvidence item, DiagnosticIndices indices) {
        json.writeStartObject();
        evidenceFields(json, item);
        json.writeArrayPropertyStart("diagnosticReferences");
        // All equal upstream occurrences are linked, so equal assessment
        // values serialize identically even when independently constructed.
        var references = new TreeSet<Integer>();
        for (var diagnostic : item.diagnostics()) references.addAll(indices.indices(diagnostic));
        for (int index : references) json.writeNumber(index);
        json.writeEndArray();
        json.writeEndObject();
    }

    private static void evidenceFields(JsonGenerator json, CoverageEvidence item) {
        json.writeStringProperty("stage", item.stage().name());
        json.writeStringProperty("ruleId", item.ruleId());
        json.writeStringProperty("context", item.context());
        json.writeStringProperty("observation", item.observation());
        json.writeObjectPropertyStart("location");
        location(json, item.location());
        json.writeEndObject();
        item.declaration().ifPresent(d -> {
            json.writeObjectPropertyStart("declarationLocation");
            provenance(json, d.provenance());
            json.writeEndObject();
        });
        item.semanticEvidence().ifPresent(e -> json.writeStringProperty("semanticAnchor", switch (e) {
            case SemanticEvidence.Declaration ignored -> "DECLARATION";
            case SemanticEvidence.Property ignored -> "PROPERTY";
            case SemanticEvidence.Expression ignored -> "EXPRESSION";
            case SemanticEvidence.ReferenceSite ignored -> "REFERENCE_SITE";
            case SemanticEvidence.AnalyzedReference ignored -> "ANALYZED_REFERENCE";
        }));
    }

    private static void location(JsonGenerator json, CoverageLocation location) {
        switch (location) {
            case CoverageLocation.SourceOccurrenceLocation o -> {
                json.writeStringProperty("type", "OCCURRENCE");
                provenance(json, o.provenance());
            }
            case CoverageLocation.PrerequisiteLocation p -> {
                json.writeStringProperty("type", "PREREQUISITE");
                json.writeStringProperty("stage", p.stage().name());
                if (p.sourcePath().isPresent()) json.writeStringProperty("path", p.sourcePath().orElseThrow().value());
                else json.writeNullProperty("path");
                json.writeStringProperty("spanUnavailableReason", p.spanUnavailableReason());
            }
        }
    }

    private static void provenance(JsonGenerator json, SourceProvenance p) {
        json.writeNumberProperty("expressionIndex", p.expressionIndex());
        span(json, p.span());
    }

    private static void span(JsonGenerator json, SourceSpan span) {
        json.writeStringProperty("path", span.sourcePath().value());
        position(json, "start", span.start());
        position(json, "end", span.end());
    }

    private static void position(JsonGenerator json, String name, SourcePosition p) {
        json.writeObjectPropertyStart(name);
        json.writeNumberProperty("offset", p.offset());
        json.writeNumberProperty("line", p.line());
        json.writeNumberProperty("column", p.column());
        json.writeEndObject();
    }

    private static void diagnostic(JsonGenerator json, SourceDiagnostic diagnostic) {
        json.writeStartObject();
        json.writeStringProperty("stage", switch (diagnostic) {
            case Diagnostic ignored -> "LEXICAL";
            case SyntaxDiagnostic ignored -> "STRUCTURAL";
            case IncludeDiagnostic ignored -> "DEPENDENCY";
            case SemanticDiagnostic ignored -> "STATIC_SEMANTIC";
            default -> throw new IllegalArgumentException("Unknown diagnostic stage");
        });
        json.writeStringProperty("code", switch (diagnostic) {
            case Diagnostic d -> d.code().name();
            case SyntaxDiagnostic d -> d.code().name();
            case IncludeDiagnostic d -> d.code().name();
            case SemanticDiagnostic d -> d.code().name();
            default -> throw new IllegalArgumentException("Unknown diagnostic code");
        });
        json.writeStringProperty("severity", diagnostic.severity().name());
        span(json, diagnostic.span());
        if (diagnostic instanceof IncludeDiagnostic d) {
            d.missingTarget().ifPresent(path -> json.writeStringProperty("missingTarget", path.value()));
        }
        json.writeEndObject();
    }

    private static final class DiagnosticIndices {
        private final Map<SourceDiagnostic, List<Integer>> byValue = new HashMap<>();

        DiagnosticIndices(List<SourceDiagnostic> diagnostics) {
            for (int i = 0; i < diagnostics.size(); i++) {
                var diagnostic = diagnostics.get(i);
                byValue.computeIfAbsent(diagnostic, ignored -> new ArrayList<>()).add(i);
            }
        }

        List<Integer> indices(SourceDiagnostic diagnostic) {
            return byValue.getOrDefault(diagnostic, List.of());
        }
    }

    public static final class ReportLimitExceededException extends RuntimeException {
        private ReportLimitExceededException(int limit) { super("Canonical completeness report exceeds " + limit + " bytes"); }
    }

    private static final class BoundedOutput extends OutputStream {
        private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        private final int limit;
        BoundedOutput(int limit) { this.limit = limit; }
        private void require(int length) {
            if (length > limit - bytes.size()) throw new ReportLimitExceededException(limit);
        }
        @Override public void write(int value) { require(1); bytes.write(value); }
        @Override public void write(byte[] buffer, int offset, int length) {
            require(length);
            bytes.write(buffer, offset, length);
        }
    }
}
