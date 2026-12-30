package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.completeness.AssessmentExecutionStatus;
import com.acf.zork.parser.source.zil.completeness.CompletenessSummary;
import com.acf.zork.parser.source.zil.completeness.LanguageCoverageStatus;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static com.acf.zork.parser.source.zil.baseline.HistoricalBaseline.require;

/** Read-only verification of individually approved, metadata-only coverage reports. */
final class CompletenessBaseline {
    static final String RESOURCE = "/zil/baseline/zork1-r119-880429-completeness.json";
    static final String SHA256 = "5a2cd2b1b9e6e8dfd736fc917a564ed776bec08b644a74bc96374b2dad2cbb1d";
    private static final int MAX_RECORD_BYTES = 16_384;

    record Reviewed(String id, String manifestSha256, String reportSha256, int reportByteLength,
                    GitRevision reviewedRevision, AssessmentExecutionStatus execution,
                    LanguageCoverageStatus coverage, CompletenessSummary counts, long diagnostics) {}

    private CompletenessBaseline() {}

    static Reviewed loadReviewed() throws IOException {
        try (var stream = CompletenessBaseline.class.getResourceAsStream(RESOURCE)) {
            return readReviewed(stream);
        }
    }

    static Reviewed readReviewed(InputStream stream) throws IOException {
        if (stream == null) throw new IOException("Missing committed reviewed completeness baseline");
        var bytes = stream.readNBytes(MAX_RECORD_BYTES + 1);
        require(bytes.length <= MAX_RECORD_BYTES && SHA256.equals(HistoricalBaseline.sha256(bytes)),
                "Reviewed completeness record differs from its approved SHA-256");
        // Authenticate before interpreting any record supplied to the verification gate.
        var node = JsonMapper.builder().build().readTree(bytes);
        require(node.get("schemaVersion").intValue() == 1
                        && "REVIEWED_ACCEPTED".equals(node.get("reviewState").stringValue())
                        && node.get("exhaustive").booleanValue(),
                "Expected a reviewed, exhaustive completeness record");
        var counts = node.get("summary");
        var summary = new CompletenessSummary(counts.get("inventoried").longValue(), counts.get("supported").longValue(),
                counts.get("recognizedUnsupported").longValue(), counts.get("unclassified").longValue(),
                counts.get("outOfScope").longValue(), counts.get("suppressed").longValue(),
                counts.get("evidenceGaps").longValue(), counts.get("pending").longValue());
        require(summary.classified() == counts.get("classified").longValue(), "Reviewed count conservation differs");
        return new Reviewed(node.get("inventory").stringValue(), node.get("manifestSha256").stringValue(),
                node.get("reportSha256").stringValue(), node.get("reportByteLength").intValue(),
                new GitRevision(node.get("reviewedImporterRevision").stringValue()),
                AssessmentExecutionStatus.valueOf(node.get("executionStatus").stringValue()),
                LanguageCoverageStatus.valueOf(node.get("coverageStatus").stringValue()),
                summary, counts.get("upstreamDiagnostics").longValue());
    }

    static void requireReviewedManifest(Reviewed reviewed, SourceManifest manifest) {
        require(HistoricalBaseline.reviewedManifest().equals(manifest)
                        && HistoricalBaseline.MANIFEST_SHA256.equals(reviewed.manifestSha256())
                        && reviewed.manifestSha256().equals(HistoricalBaseline.sha256(new SourceManifestCodec().write(manifest))),
                "Completeness verification requires the independently reviewed manifest");
    }

    static void verify(Reviewed reviewed, CompletenessCorpusReport.Candidate actual, ToolIdentity tool) {
        require(reviewed.id().equals(actual.id()), "No reviewed completeness record for inventory");
        require(reviewed.manifestSha256().equals(actual.manifestSha256()), "Completeness manifest digest differs");
        require(actual.accounted() && reviewed.execution() == actual.execution()
                        && reviewed.coverage() == actual.coverage() && reviewed.counts().equals(actual.counts())
                        && reviewed.diagnostics() == actual.upstreamDiagnostics(),
                "Completeness status or accounting differs from reviewed record");
        var comparison = withReviewedRevision(actual.reportBytes(), tool, reviewed.reviewedRevision());
        require(comparison.length == reviewed.reportByteLength()
                        && reviewed.reportSha256().equals(HistoricalBaseline.sha256(comparison)),
                "Completeness metadata differs from reviewed baseline");
    }

    /**
     * Compare the exact canonical report bytes, projecting only the volatile tool
     * implementation revision back to the approved revision. Preserve the actual
     * run identity in the original report. All other bytes remain significant.
     * Require the complete canonical tool object exactly once; fail closed on
     * missing, mismatched or duplicate identities.
     */
    static byte[] withReviewedRevision(byte[] actual, ToolIdentity tool, GitRevision reviewedRevision) {
        byte[] current = toolObject(tool, tool.implementationRevision());
        byte[] reviewed = toolObject(tool, reviewedRevision);
        int start = -1;
        for (int i = 0; i <= actual.length - current.length; i++) {
            if (actual[i] == current[0] && Arrays.equals(actual, i, i + current.length, current, 0, current.length)) {
                require(start < 0, "Duplicate canonical tool identity");
                start = i;
            }
        }
        require(start >= 0, "Missing or mismatched canonical tool identity");
        byte[] result = new byte[actual.length - current.length + reviewed.length];
        System.arraycopy(actual, 0, result, 0, start);
        System.arraycopy(reviewed, 0, result, start, reviewed.length);
        System.arraycopy(actual, start + current.length, result, start + reviewed.length,
                actual.length - start - current.length);
        return result;
    }

    private static byte[] toolObject(ToolIdentity tool, GitRevision revision) {
        return ("\"tool\":{\"name\":\"" + tool.name() + "\",\"version\":\"" + tool.version()
                + "\",\"implementationRevision\":\"" + revision.value() + "\"}").getBytes(StandardCharsets.US_ASCII);
    }
}
