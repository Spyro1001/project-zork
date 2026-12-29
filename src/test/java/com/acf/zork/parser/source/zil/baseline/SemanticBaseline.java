package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** Read-only acceptance gate for the independently reviewed metadata, not a snapshot updater. */
final class SemanticBaseline {
    static final String RESOURCE = "/zil/baseline/zork1-r119-880429-semantic.json";
    static final String SHA256 = "601e7adbe6ab233684fa5e1656bcb6b45e414341caebdeaac4780b2c09adea33";

    enum Mode {
        VERIFY, CHARACTERIZE;

        static Mode parse(String value) {
            return switch (value) {
                case "verify" -> VERIFY;
                case "characterize" -> CHARACTERIZE;
                case null, default -> throw new IllegalArgumentException(
                        "Semantic corpus mode must be verify or characterize");
            };
        }

        void checkDigest(String supplied) {
            if (supplied == null || supplied.isBlank()) return;
            if (!supplied.matches("[0-9a-f]{64}")) {
                throw new IllegalArgumentException("Invalid semantic baseline SHA-256");
            }
            if (this == VERIFY && !SHA256.equals(supplied)) {
                throw new IllegalArgumentException("Verification cannot override the reviewed baseline SHA-256");
            }
        }
    }

    private SemanticBaseline() {}

    static byte[] loadReviewed() throws IOException {
        try (var stream = SemanticBaseline.class.getResourceAsStream(RESOURCE)) {
            return readReviewed(stream);
        }
    }

    static byte[] readReviewed(InputStream stream) throws IOException {
        if (stream == null) {
            throw new IOException("Missing committed reviewed semantic baseline");
        }
        // Authenticate exact canonical v1 bytes before use. Any modification,
        // including malformed JSON or a schema change, fails this independent pin.
        byte[] bytes = stream.readNBytes(1_048_577);
        HistoricalBaseline.require(bytes.length <= 1_048_576 && SHA256.equals(HistoricalBaseline.sha256(bytes)),
                "Reviewed semantic baseline is corrupt, incompatible or differs from its approved SHA-256");
        return bytes;
    }

    static void requireReviewedManifest(SourceManifest manifest) {
        HistoricalBaseline.require(HistoricalBaseline.reviewedManifest().equals(manifest),
                "Semantic verification requires the independently reviewed source manifest");
    }

    static void verify(byte[] reviewed, byte[] actual) {
        HistoricalBaseline.require(Arrays.equals(reviewed, actual),
                "Semantic metadata differs from the reviewed baseline");
    }
}
