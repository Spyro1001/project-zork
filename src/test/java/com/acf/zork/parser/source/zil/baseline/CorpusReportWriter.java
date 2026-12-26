package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.diagnostic.DiagnosticCode;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnosticCode;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.core.json.JsonWriteFeature;
import tools.jackson.core.util.DefaultIndenter;
import tools.jackson.core.util.DefaultPrettyPrinter;
import tools.jackson.core.util.Separators;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Explicit metadata-only JSON mapping; never serialize a lexical result, AST or diagnostic message. */
final class CorpusReportWriter {
    static final String FILE_NAME = "corpus-report.json";
    private static final JsonMapper MAPPER = JsonMapper.builder(JsonFactory.builder()
            .disable(JsonWriteFeature.ESCAPE_NON_ASCII, JsonWriteFeature.ESCAPE_FORWARD_SLASHES)
            .enable(JsonWriteFeature.WRITE_HEX_UPPER_CASE).build()).build();

    byte[] render(CorpusReport report) {
        var output = new ByteArrayOutputStream();
        var indent = new DefaultIndenter("  ", "\n");
        var separators = Separators.createDefaultInstance()
                .withObjectNameValueSpacing(Separators.Spacing.AFTER)
                .withObjectEntrySpacing(Separators.Spacing.NONE)
                .withArrayElementSpacing(Separators.Spacing.NONE)
                .withObjectEmptySeparator("").withArrayEmptySeparator("");
        var pretty = new DefaultPrettyPrinter(separators).withObjectIndenter(indent).withArrayIndenter(indent);
        try (JsonGenerator json = MAPPER.writer().with(pretty).createGenerator(
                new OutputStreamWriter(output, StandardCharsets.UTF_8.newEncoder()))) {
            json.writeStartObject();
            json.writeNumberProperty("schemaVersion", CorpusReport.SCHEMA_VERSION);
            json.writeStringProperty("status", report.status().name());
            json.writeStringProperty("manifestSha256", report.manifestSha256().value());
            identity(json, report);
            json.writeObjectPropertyStart("totals");
            json.writeNumberProperty("files", report.files().size());
            json.writeNumberProperty("acceptedFiles", report.acceptedFiles());
            json.writeNumberProperty("rejectedFiles", report.rejectedFiles());
            json.writeNumberProperty("rawBytes", report.rawBytes());
            json.writeNumberProperty("decodedUtf16Length", report.decodedUtf16Length());
            json.writeNumberProperty("tokensIncludingEof", report.tokensIncludingEof());
            json.writeNumberProperty("eofTokens", report.files().size());
            counts(json, report.diagnostics().toList());
            json.writeEndObject();
            json.writeObjectPropertyStart("checks");
            json.writeBooleanProperty("lexicalCoverage", true);
            json.writeBooleanProperty("tokenOccurrenceConservation", true);
            json.writeBooleanProperty("spanAndDiagnosticProvenance", true);
            json.writeBooleanProperty("documentAcceptance", true);
            json.writeNumberProperty("executionPasses", CorpusReport.PASSES);
            json.writeBooleanProperty("freshForwardEquivalent", true);
            json.writeBooleanProperty("sharedReverseEquivalent", true);
            json.writeEndObject();
            json.writeArrayPropertyStart("files");
            for (var file : report.files()) writeFile(json, file);
            json.writeEndArray();
            json.writeEndObject();
            json.writeRaw('\n');
        }
        return output.toByteArray();
    }

    private static void identity(JsonGenerator json, CorpusReport report) {
        var identity = report.identity();
        var source = identity.source();
        json.writeObjectPropertyStart("source");
        json.writeStringProperty("repository", source.sourceRevision().repository());
        json.writeStringProperty("revision", source.sourceRevision().revision().value());
        json.writeNumberProperty("release", source.release());
        json.writeStringProperty("serial", source.serial());
        json.writeStringProperty("entryPoint", source.entryPath().value());
        json.writeStringProperty("encoding", source.encoding().name());
        json.writeObjectPropertyStart("buildOptions");
        for (var option : source.buildOptions().definitions().entrySet()) {
            json.writeStringProperty(option.getKey(), option.getValue());
        }
        json.writeEndObject();
        json.writeEndObject();
        json.writeObjectPropertyStart("tool");
        json.writeStringProperty("name", identity.tool().name());
        json.writeStringProperty("version", identity.tool().version());
        json.writeStringProperty("implementationRevision", identity.tool().implementationRevision().value());
        json.writeEndObject();
    }

    private static void writeFile(JsonGenerator json, CorpusFileReport file) {
        json.writeStartObject();
        json.writeStringProperty("path", file.entry().path().value());
        json.writeNumberProperty("rawBytes", file.entry().byteLength());
        json.writeStringProperty("sha256", file.entry().sha256().value());
        json.writeNumberProperty("decodedUtf16Length", file.decodedUtf16Length());
        json.writeNumberProperty("tokensIncludingEof", file.tokensIncludingEof());
        json.writeNumberProperty("eofTokens", 1);
        json.writeBooleanProperty("documentAccepted", file.documentAccepted());
        if (file.topLevelExpressions().isPresent()) {
            json.writeNumberProperty("topLevelExpressions", file.topLevelExpressions().getAsInt());
        }
        counts(json, file.diagnostics());
        json.writeArrayPropertyStart("diagnostics");
        for (var diagnostic : file.diagnostics()) {
            json.writeStartObject();
            json.writeStringProperty("stage", diagnostic.stage().name());
            json.writeStringProperty("code", diagnostic.code().name());
            json.writeStringProperty("severity", diagnostic.severity().name());
            span(json, "primarySpan", diagnostic.span());
            diagnostic.relatedSpan().ifPresent(related -> span(json, "relatedSpan", related));
            json.writeEndObject();
        }
        json.writeEndArray();
        json.writeEndObject();
    }

    private static void counts(JsonGenerator json, List<CorpusDiagnostic> diagnostics) {
        json.writeNumberProperty("diagnosticCount", diagnostics.size());
        json.writeObjectPropertyStart("byStage");
        for (var stage : CorpusDiagnostic.Stage.values()) {
            json.writeNumberProperty(stage.name(), diagnostics.stream().filter(d -> d.stage() == stage).count());
        }
        json.writeEndObject();
        json.writeObjectPropertyStart("bySeverity");
        for (var severity : DiagnosticSeverity.values()) {
            json.writeNumberProperty(severity.name(), diagnostics.stream().filter(d -> d.severity() == severity).count());
        }
        json.writeEndObject();
        json.writeObjectPropertyStart("byCode");
        json.writeObjectPropertyStart("LEXICAL");
        for (var code : DiagnosticCode.values()) {
            json.writeNumberProperty(code.name(), diagnostics.stream().filter(d -> d.code() == code).count());
        }
        json.writeEndObject();
        json.writeObjectPropertyStart("SYNTAX");
        for (var code : SyntaxDiagnosticCode.values()) {
            json.writeNumberProperty(code.name(), diagnostics.stream().filter(d -> d.code() == code).count());
        }
        json.writeEndObject();
        json.writeEndObject();
    }

    private static void span(JsonGenerator json, String property, SourceSpan span) {
        json.writeObjectPropertyStart(property);
        position(json, "start", span.start());
        position(json, "end", span.end());
        json.writeEndObject();
    }

    private static void position(JsonGenerator json, String property, SourcePosition position) {
        json.writeObjectPropertyStart(property);
        json.writeNumberProperty("offset", position.offset());
        json.writeNumberProperty("line", position.line());
        json.writeNumberProperty("column", position.column());
        json.writeEndObject();
    }

    /** Clear the previous completion marker before validating any execution prerequisite. */
    Path prepare(Path directory) throws IOException {
        Files.createDirectories(directory);
        Path destination = directory.resolve(FILE_NAME);
        Files.deleteIfExists(destination);
        return destination;
    }

    /** No non-atomic fallback. The temporary file is never a completion marker. */
    void publish(Path destination, CorpusReport report) throws IOException {
        byte[] bytes = render(report);
        Path temporary = Files.createTempFile(destination.toAbsolutePath().getParent(), ".corpus-", ".tmp");
        boolean moved = false;
        try {
            Files.write(temporary, bytes);
            HistoricalBaseline.require(!Thread.currentThread().isInterrupted(), "Corpus execution interrupted");
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            moved = true;
        } finally {
            if (!moved) Files.deleteIfExists(temporary);
        }
    }
}
