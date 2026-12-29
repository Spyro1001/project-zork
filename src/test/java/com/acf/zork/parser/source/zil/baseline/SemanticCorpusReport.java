package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.include.IncludeDiagnostic;
import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import com.acf.zork.parser.source.zil.semantic.*;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Test-only, metadata-only characterization. Do not serialize a model,
 * identifier, expression, diagnostic message or candidate/target relationship. */
final class SemanticCorpusReport {
    enum Status { INCLUDE_REJECTED, SEMANTIC_REJECTED, COMPLETE }

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final Status status;
    private final String manifestDigest;
    private final Map<String, Long> counts;
    private final List<Finding> diagnostics;
    private final String occurrenceFingerprint;

    private record Finding(String stage, String code, String severity, String path,
                           int start, int end, int line, int column) {
        static Finding of(SourceDiagnostic diagnostic) {
            String stage = switch (diagnostic) {
                case Diagnostic ignored -> "LEXICAL";
                case SyntaxDiagnostic ignored -> "SYNTAX";
                case IncludeDiagnostic ignored -> "INCLUDE";
                case SemanticDiagnostic ignored -> "SEMANTIC";
                default -> throw new IllegalArgumentException("Unexpected diagnostic stage");
            };
            String code = switch (diagnostic) {
                case Diagnostic d -> d.code().name();
                case SyntaxDiagnostic d -> d.code().name();
                case IncludeDiagnostic d -> d.code().name();
                case SemanticDiagnostic d -> d.code().name();
                default -> throw new IllegalArgumentException("Unexpected diagnostic stage");
            };
            var span = diagnostic.span();
            return new Finding(stage, code, diagnostic.severity().name(), span.sourcePath().value(),
                    span.start().offset(), span.end().offset(), span.start().line(), span.start().column());
        }

        void write(JsonGenerator json) {
            json.writeStartObject();
            json.writeStringProperty("stage", stage);
            json.writeStringProperty("code", code);
            json.writeStringProperty("severity", severity);
            json.writeStringProperty("path", path);
            json.writeNumberProperty("startOffset", start);
            json.writeNumberProperty("endOffset", end);
            json.writeNumberProperty("line", line);
            json.writeNumberProperty("column", column);
            json.writeEndObject();
        }
    }

    private SemanticCorpusReport(Status status, String manifestDigest, Map<String, Long> counts,
                                 List<SourceDiagnostic> findings, String occurrenceFingerprint) {
        this.status = status;
        this.occurrenceFingerprint = occurrenceFingerprint;
        this.manifestDigest = manifestDigest;
        this.counts = new TreeMap<>(counts);
        diagnostics = findings.stream().map(Finding::of).toList();
        count(this.counts, "diagnostics", diagnostics.size());
        for (var finding : diagnostics) {
            increment(this.counts, "diagnostic.stage." + finding.stage());
            increment(this.counts, "diagnostic.code." + finding.stage() + "." + finding.code());
            increment(this.counts, "diagnostic.severity." + finding.severity());
        }
    }

    static SemanticCorpusReport characterize(VerifiedSource source, ToolIdentity tool) {
        return characterize(source, tool, SemanticAnalysisLimits.DEFAULT);
    }

    static SemanticCorpusReport characterize(VerifiedSource source, ToolIdentity tool, SemanticAnalysisLimits limits) {
        var resolved = new IncludeResolver().resolve(source, tool);
        var digest = HistoricalBaseline.sha256(new SourceManifestCodec().write(source.manifest()));
        var counts = new TreeMap<String, Long>();
        count(counts, "inventoryFiles", source.files().size());
        if (resolved instanceof IncludeResolutionResult.Failure failure) {
            return new SemanticCorpusReport(Status.INCLUDE_REJECTED, digest, counts, failure.diagnostics(), null);
        }
        var accepted = ((IncludeResolutionResult.Success) resolved).source();
        count(counts, "resolvedDocuments", accepted.documents().size());
        count(counts, "unreferencedFiles", accepted.unreferencedFiles().size());
        count(counts, "includeOccurrences", accepted.occurrences().size());

        var analyzer = new StaticSemanticAnalyzer();
        var result = analyzer.analyze(accepted, limits);
        if (result instanceof SemanticAnalysisResult.Failure failure) {
            return new SemanticCorpusReport(Status.SEMANTIC_REJECTED, digest, counts, failure.diagnostics(), null);
        }
        var model = ((SemanticAnalysisResult.Success) result).model();
        count(counts, "declarations", model.declarations().size());
        count(counts, "unacceptedCandidates", model.unacceptedCandidates().size());
        count(counts, "symbolKeys", model.symbolIndex().entries().size());
        count(counts, "references", model.references().size());
        for (var kind : DeclarationKind.values()) count(counts, "declaration.kind." + kind, 0);
        for (var context : DeclarationContext.values()) count(counts, "unaccepted.context." + context, 0);
        for (var role : PropertyRole.values()) count(counts, "property.role." + role, 0);
        for (var disposition : PropertyDisposition.values()) count(counts, "property.disposition." + disposition, 0);
        for (var kind : ExpressionKind.values()) count(counts, "expression.kind." + kind, 0);
        for (var domain : SymbolDomain.values()) {
            count(counts, "symbol.domain." + domain, 0);
            count(counts, "reference.domain." + domain, 0);
        }
        for (var disposition : List.of("RESOLVED", "UNRESOLVED", "AMBIGUOUS", "REVIEW_REQUIRED")) {
            count(counts, "reference.disposition." + disposition, 0);
        }
        count(counts, "ambiguousSymbolKeys", 0);
        count(counts, "symbols", 0);
        count(counts, "indexedOccurrences", 0);
        count(counts, "properties", 0);
        count(counts, "expressions", 0);
        for (var declaration : model.declarations()) {
            increment(counts, "declaration.kind." + declaration.kind());
            count(counts, "symbols", declaration.symbols().size());
            count(counts, "properties", declaration.properties().size());
            for (var symbol : declaration.symbols()) {
                increment(counts, "symbol.domain." + symbol.domain());
                increment(counts, "symbol.eligibility." + symbol.eligibility());
            }
            for (var property : declaration.properties()) {
                increment(counts, "property.role." + property.classification().role());
                increment(counts, "property.disposition." + property.classification().disposition());
                count(counts, "expressions", property.expressions().size());
                for (var expression : property.expressions()) {
                    increment(counts, "expression.kind." + expression.kind());
                }
            }
        }
        for (var candidate : model.unacceptedCandidates()) {
            increment(counts, "unaccepted.context." + candidate.context());
            increment(counts, "unaccepted.kind." + candidate.kind());
        }
        for (var group : model.symbolIndex().entries().values()) {
            count(counts, "indexedOccurrences", group.occurrences().size());
            if (group.occurrences().size() > 1) increment(counts, "ambiguousSymbolKeys");
        }
        for (var analysis : model.references()) {
            String disposition = switch (analysis.resolution()) {
                case ResolvedReference ignored -> "RESOLVED";
                case UnresolvedReference ignored -> "UNRESOLVED";
                case AmbiguousReference ignored -> "AMBIGUOUS";
                case ReviewRequiredReference ignored -> "REVIEW_REQUIRED";
            };
            increment(counts, "reference.disposition." + disposition);
            increment(counts, "reference.domain." + analysis.reference().domain());
            increment(counts, "reference.domainDisposition." + analysis.reference().domain() + "." + disposition);
        }
        return new SemanticCorpusReport(Status.COMPLETE, digest, counts, model.diagnostics(), SemanticOccurrenceFingerprint.of(model));
    }

    private static void increment(Map<String, Long> counts, String key) { count(counts, key, 1); }
    private static void count(Map<String, Long> counts, String key, long amount) {
        counts.merge(key, amount, Math::addExact);
    }

    Status status() { return status; }

    /** Metadata regression bytes intentionally exclude importer revision, which
     * changes with each implementation. The surrounding report records it. */
    byte[] baselineBytes() { return render(null); }
    byte[] reportBytes(ToolIdentity tool) { return render(java.util.Objects.requireNonNull(tool)); }

    private byte[] render(ToolIdentity tool) {
        var bytes = new ByteArrayOutputStream();
        // Pin LF rather than relying on the platform-default pretty printer.
        var indentation = new DefaultIndenter("  ", "\n");
        var pretty = new DefaultPrettyPrinter().withObjectIndenter(indentation).withArrayIndenter(indentation);
        try (var json = MAPPER.writer().with(pretty).createGenerator(bytes)) {
            json.writeStartObject();
            json.writeNumberProperty("schemaVersion", 1);
            json.writeStringProperty("status", status.name());
            json.writeStringProperty("manifestSha256", manifestDigest);
            if (occurrenceFingerprint != null) json.writeStringProperty("occurrenceMetadataSha256", occurrenceFingerprint);
            if (tool != null) {
                json.writeStringProperty("importerName", tool.name());
                json.writeStringProperty("importerVersion", tool.version());
                json.writeStringProperty("importerRevision", tool.implementationRevision().value());
                json.writeStringProperty("baselineSha256", HistoricalBaseline.sha256(baselineBytes()));
            }
            json.writeObjectPropertyStart("counts");
            counts.forEach(json::writeNumberProperty);
            json.writeEndObject();
            json.writeArrayPropertyStart("diagnostics");
            diagnostics.forEach(finding -> finding.write(json));
            json.writeEndArray();
            json.writeEndObject();
            json.writeRaw('\n');
        }
        return bytes.toByteArray();
    }
}
