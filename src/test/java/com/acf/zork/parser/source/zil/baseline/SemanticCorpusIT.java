package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/** Opt-in, explicitly supplied local corpus only; acquisition is out of scope. */
class SemanticCorpusIT {
    static final String MANIFEST_PROPERTY = "zork.semantic.manifest";
    static final String MANIFEST_DIGEST_PROPERTY = "zork.semantic.manifest.sha256";
    static final String MODE_PROPERTY = "zork.semantic.mode";
    static final String BASELINE_PROPERTY = "zork.semantic.baseline.sha256";
    static final String RESULTS_PROPERTY = "zork.semantic.results.directory";
    static final String REPORT_NAME = "semantic-report.json";

    @Test
    @Timeout(value = 180, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void characterizeVerifiedCorpus() {
        String stage = "report preparation";
        try {
            var destination = prepare(Path.of(System.getProperty(RESULTS_PROPERTY, "target/semantic-corpus-results")));
            stage = "baseline prerequisite";
            var mode = SemanticBaseline.Mode.parse(System.getProperty(MODE_PROPERTY, "verify"));
            var suppliedDigest = System.getProperty(BASELINE_PROPERTY);
            mode.checkDigest(suppliedDigest);
            var reviewed = mode == SemanticBaseline.Mode.VERIFY ? SemanticBaseline.loadReviewed() : null;
            stage = "source root prerequisite";
            var root = CorpusPrerequisites.root(System.getProperty(HistoricalBaseline.ROOT_PROPERTY));
            stage = "importer identity prerequisite";
            var tool = CorpusPrerequisites.tool(System.getProperty(CorpusPrerequisites.REVISION_PROPERTY));
            stage = "reviewed manifest prerequisite";
            var manifest = manifest(System.getProperty(MANIFEST_PROPERTY), System.getProperty(MANIFEST_DIGEST_PROPERTY));
            if (mode == SemanticBaseline.Mode.VERIFY) {
                SemanticBaseline.requireReviewedManifest(manifest);
            }
            stage = "verification and characterization";
            var original = HistoricalSourceChecks.accept(root, manifest);
            var report = SemanticCorpusReport.characterize(original, tool);
            var repeated = SemanticCorpusReport.characterize(original, tool);
            HistoricalBaseline.require(Arrays.equals(report.reportBytes(tool), repeated.reportBytes(tool)),
                    "Repeated semantic metadata differs");
            HistoricalBaseline.require(original.equals(HistoricalSourceChecks.accept(root, manifest)),
                    "Post-execution source differs");
            stage = "report publication";
            publish(destination, report.reportBytes(tool));
            stage = "baseline comparison";
            if (mode == SemanticBaseline.Mode.VERIFY) {
                SemanticBaseline.verify(reviewed, report.baselineBytes());
            } else if (suppliedDigest != null && !suppliedDigest.isBlank()) {
                HistoricalBaseline.require(suppliedDigest.equals(HistoricalBaseline.sha256(report.baselineBytes())),
                        "Characterized semantic metadata differs from the supplied digest");
            }
            HistoricalBaseline.require(report.status() == SemanticCorpusReport.Status.COMPLETE,
                    "Semantic characterization is incomplete; inspect metadata report");
            System.out.println("Semantic corpus " + mode + ": " + report.status()
                    + "; baseline SHA-256 " + HistoricalBaseline.sha256(report.baselineBytes()));
        } catch (IOException | RuntimeException | StackOverflowError failure) {
            // Do not disclose source contents or exception messages in build logs.
            throw new AssertionError("Semantic corpus execution failed during " + stage + ": "
                    + failure.getClass().getSimpleName());
        }
    }

    static SourceManifest manifest(String path, String expectedDigest) throws IOException {
        if (path == null || path.isBlank()) {
            if (expectedDigest != null && !expectedDigest.isBlank()
                    && !HistoricalBaseline.MANIFEST_SHA256.equals(expectedDigest)) {
                throw new IllegalArgumentException("Built-in reviewed manifest digest differs");
            }
            return HistoricalBaseline.loadReviewed();
        }
        if (expectedDigest == null || !expectedDigest.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("External manifest requires its independently reviewed SHA-256");
        }
        byte[] bytes;
        try (var stream = Files.newInputStream(Path.of(path))) {
            bytes = stream.readNBytes(SourceManifestCodec.MAX_DOCUMENT_BYTES + 1);
        }
        if (bytes.length > SourceManifestCodec.MAX_DOCUMENT_BYTES
                || !expectedDigest.equals(HistoricalBaseline.sha256(bytes))) {
            throw new IllegalArgumentException("External manifest size or digest differs");
        }
        var codec = new SourceManifestCodec();
        var manifest = codec.read(bytes);
        if (!Arrays.equals(bytes, codec.write(manifest))) {
            throw new IllegalArgumentException("External manifest is not canonical");
        }
        return manifest;
    }

    static Path prepare(Path directory) throws IOException {
        Files.createDirectories(directory);
        var destination = directory.resolve(REPORT_NAME);
        Files.deleteIfExists(destination);
        return destination;
    }

    static void publish(Path destination, byte[] bytes) throws IOException {
        var temporary = Files.createTempFile(destination.toAbsolutePath().getParent(), ".semantic-", ".tmp");
        try {
            Files.write(temporary, bytes);
            HistoricalBaseline.require(!Thread.currentThread().isInterrupted(), "Semantic corpus execution interrupted");
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
