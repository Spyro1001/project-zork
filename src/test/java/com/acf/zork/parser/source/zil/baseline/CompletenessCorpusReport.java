package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.include.IncludeResolver;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import com.acf.zork.parser.source.zil.semantic.StaticSemanticAnalyzer;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static com.acf.zork.parser.source.zil.baseline.HistoricalBaseline.require;
import static com.acf.zork.parser.source.zil.completeness.PipelineReportAssertions.assertOriginalOccurrences;
import static com.acf.zork.parser.source.zil.completeness.PipelineReportAssertions.assertProjection;

/** Test-tooling characterization only. Never exports source text or accepts a baseline. */
final class CompletenessCorpusReport {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    record Candidate(String id, String manifestSha256, AssessmentExecutionStatus execution,
                     LanguageCoverageStatus coverage, boolean exhaustive, CompletenessSummary counts,
                     long upstreamDiagnostics, byte[] reportBytes) {
        Candidate {
            if (!id.matches("[a-z0-9-]+")) throw new IllegalArgumentException("Invalid corpus identifier");
            reportBytes = reportBytes.clone();
        }

        @Override public byte[] reportBytes() { return reportBytes.clone(); }

        String fileName() { return id + "-coverage-candidate.json"; }
        String sha256() { return HistoricalBaseline.sha256(reportBytes); }

        boolean accounted() {
            return execution == AssessmentExecutionStatus.COMPLETE && exhaustive
                    && coverage != LanguageCoverageStatus.UNDETERMINED
                    && counts.evidenceGaps() == 0 && counts.pending() == 0;
        }
    }

    private CompletenessCorpusReport() {}

    static Candidate characterize(String id, Path root, SourceManifest manifest, ToolIdentity tool) {
        var original = HistoricalSourceChecks.accept(root, manifest);
        var assessment = assess(original, tool);
        var writer = new CompletenessReportWriter();
        byte[] bytes = writer.write(assessment);
        assertProjection(assessment, bytes);

        // Re-acquire and verify the complete manifest, not merely replay an object.
        var repeatedSource = HistoricalSourceChecks.accept(root, manifest);
        require(original.equals(repeatedSource), "Source differs before independent repeat");
        var repeated = assess(repeatedSource, tool);
        require(Arrays.equals(bytes, writer.write(repeated)), "Repeated completeness metadata differs");
        require(original.equals(HistoricalSourceChecks.accept(root, manifest)), "Post-execution source differs");

        return new Candidate(id, HistoricalBaseline.sha256(new SourceManifestCodec().write(manifest)),
                assessment.executionStatus(), assessment.coverageStatus(),
                assessment.inventory().hasExhaustivenessEvidence(), CompletenessSummary.from(assessment),
                assessment.upstreamDiagnostics().size(), bytes);
    }

    private static CompletenessAssessment assess(VerifiedSource source, ToolIdentity tool) {
        var resolved = new IncludeResolver().resolve(source, tool);
        var recognizer = new UnsupportedConstructRecognizer();
        var assessor = new CompletenessAssessor();
        CompletenessAssessment result;
        if (resolved instanceof IncludeResolutionResult.Success success) {
            var semantic = new StaticSemanticAnalyzer().analyze(success.source());
            var recognition = recognizer.recognize(semantic);
            result = assessor.assess(semantic, recognition);
            require(semantic.identity().equals(result.identity()), "Semantic import identity differs");
            require(semantic.diagnostics().equals(result.upstreamDiagnostics()), "Semantic diagnostics differ");
            require(recognition.scope().equals(result.scope()), "Recognition scope differs");
            assertOriginalOccurrences(semantic, result);
        } else {
            var recognition = recognizer.recognize(resolved);
            result = assessor.assess(resolved, recognition);
            require(resolved.identity().equals(result.identity()), "Dependency import identity differs");
            require(resolved.diagnostics().equals(result.upstreamDiagnostics()), "Dependency diagnostics differ");
        }
        require(source.manifest().equals(result.scope().manifest()), "Completeness manifest differs");
        require(tool.equals(result.identity().tool()), "Completeness importer identity differs");
        return result;
    }

    /** Canonical consolidated count/index document; each occurrence stays in its own report. */
    static byte[] index(List<Candidate> candidates) {
        var ordered = candidates.stream().sorted(Comparator.comparing(Candidate::id)).toList();
        if (ordered.isEmpty() || ordered.stream().map(Candidate::id).distinct().count() != ordered.size()) {
            throw new IllegalArgumentException("Expected nonempty distinct corpus candidates");
        }
        var totals = new CompletenessSummary(0, 0, 0, 0, 0, 0, 0, 0);
        long diagnostics = 0;
        var output = new ByteArrayOutputStream();
        try (var json = MAPPER.writer().createGenerator(output)) {
            json.writeStartObject();
            json.writeNumberProperty("schemaVersion", 1);
            json.writeStringProperty("reviewState", "UNREVIEWED_CANDIDATE");
            json.writeNumberProperty("corpusCount", ordered.size());
            json.writeBooleanProperty("allRequestedInventoriesAccounted", ordered.stream().allMatch(Candidate::accounted));
            json.writeArrayPropertyStart("corpora");
            for (var candidate : ordered) {
                json.writeStartObject();
                json.writeStringProperty("id", candidate.id());
                json.writeStringProperty("manifestSha256", candidate.manifestSha256());
                json.writeStringProperty("report", candidate.fileName());
                json.writeStringProperty("reportSha256", candidate.sha256());
                json.writeStringProperty("executionStatus", candidate.execution().name());
                json.writeStringProperty("coverageStatus", candidate.coverage().name());
                json.writeBooleanProperty("exhaustive", candidate.exhaustive());
                json.writeObjectPropertyStart("summary");
                writeCounts(json, candidate.counts(), candidate.upstreamDiagnostics());
                json.writeEndObject();
                json.writeEndObject();
                totals = plus(totals, candidate.counts());
                diagnostics = Math.addExact(diagnostics, candidate.upstreamDiagnostics());
            }
            json.writeEndArray();
            json.writeObjectPropertyStart("summary");
            writeCounts(json, totals, diagnostics);
            json.writeEndObject();
            json.writeEndObject();
            json.writeRaw('\n');
        }
        return output.toByteArray();
    }

    private static CompletenessSummary plus(CompletenessSummary a, CompletenessSummary b) {
        return new CompletenessSummary(Math.addExact(a.inventoried(), b.inventoried()),
                Math.addExact(a.supported(), b.supported()),
                Math.addExact(a.recognizedUnsupported(), b.recognizedUnsupported()),
                Math.addExact(a.unclassified(), b.unclassified()), Math.addExact(a.outOfScope(), b.outOfScope()),
                Math.addExact(a.suppressed(), b.suppressed()), Math.addExact(a.evidenceGaps(), b.evidenceGaps()),
                Math.addExact(a.pending(), b.pending()));
    }

    private static void writeCounts(JsonGenerator json, CompletenessSummary c, long diagnostics) {
        json.writeNumberProperty("inventoried", c.inventoried());
        json.writeNumberProperty("classified", c.classified());
        json.writeNumberProperty("supported", c.supported());
        json.writeNumberProperty("recognizedUnsupported", c.recognizedUnsupported());
        json.writeNumberProperty("unclassified", c.unclassified());
        json.writeNumberProperty("outOfScope", c.outOfScope());
        json.writeNumberProperty("suppressed", c.suppressed());
        json.writeNumberProperty("evidenceGaps", c.evidenceGaps());
        json.writeNumberProperty("pending", c.pending());
        json.writeNumberProperty("upstreamDiagnostics", diagnostics);
    }
}
