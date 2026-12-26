package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.verification.SourceVerificationCode;
import com.acf.zork.parser.source.zil.verification.SourceVerificationResult;
import com.acf.zork.parser.source.zil.verification.SourceVerifier;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;

import static com.acf.zork.parser.source.zil.baseline.HistoricalBaseline.require;
import static com.acf.zork.parser.source.zil.baseline.HistoricalBaseline.sha256;
import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;

/** Integration checks shared by the opt-in JUnit suite; diagnostics never print source text. */
final class HistoricalSourceChecks {
    private HistoricalSourceChecks() {}

    enum Mutation {
        SUBSTITUTE(SOURCE_DIGEST_MISMATCH),
        INSERT(SOURCE_LENGTH_MISMATCH),
        DELETE(SOURCE_LENGTH_MISMATCH),
        TRUNCATE(SOURCE_LENGTH_MISMATCH),
        EMPTY(SOURCE_LENGTH_MISMATCH),
        MISSING(SOURCE_FILE_NOT_FOUND),
        RENAME(SOURCE_FILE_NOT_FOUND),
        CRLF(SOURCE_LENGTH_MISMATCH),
        UTF8_BOM(SOURCE_LENGTH_MISMATCH),
        TRAILING_SPACE(SOURCE_LENGTH_MISMATCH),
        APPEND_LF(SOURCE_LENGTH_MISMATCH);

        final SourceVerificationCode code;

        Mutation(SourceVerificationCode code) {
            this.code = code;
        }

        void apply(Path path, byte[] original) throws IOException {
            switch (this) {
                case SUBSTITUTE -> {
                    byte[] changed = original.clone();
                    changed[changed.length / 2] ^= 1;
                    Files.write(path, changed);
                }
                case INSERT -> {
                    int at = original.length / 2;
                    byte[] changed = new byte[original.length + 1];
                    System.arraycopy(original, 0, changed, 0, at);
                    changed[at] = ' ';
                    System.arraycopy(original, at, changed, at + 1, original.length - at);
                    Files.write(path, changed);
                }
                case DELETE -> {
                    int at = original.length / 2;
                    byte[] changed = new byte[original.length - 1];
                    System.arraycopy(original, 0, changed, 0, at);
                    System.arraycopy(original, at + 1, changed, at, original.length - at - 1);
                    Files.write(path, changed);
                }
                case TRUNCATE -> Files.write(path, Arrays.copyOf(original, original.length / 2));
                case EMPTY -> Files.write(path, new byte[0]);
                case MISSING -> Files.delete(path);
                case RENAME -> Files.move(path, renamed(path));
                case CRLF -> {
                    var converted = new ByteArrayOutputStream();
                    for (byte value : original) {
                        if (value == '\n') {
                            converted.write('\r');
                        }
                        converted.write(value);
                    }
                    require(converted.size() > original.length, "CRLF conversion must change bytes");
                    Files.write(path, converted.toByteArray());
                }
                case UTF8_BOM -> {
                    byte[] changed = new byte[original.length + 3];
                    changed[0] = (byte) 0xEF;
                    changed[1] = (byte) 0xBB;
                    changed[2] = (byte) 0xBF;
                    System.arraycopy(original, 0, changed, 3, original.length);
                    Files.write(path, changed);
                }
                case TRAILING_SPACE -> append(path, original, (byte) ' ');
                case APPEND_LF -> append(path, original, (byte) '\n');
            }
        }

        private static Path renamed(Path path) {
            return path.resolveSibling(path.getFileName() + ".renamed");
        }

        void restore(Path path, byte[] original) throws IOException {
            if (this == RENAME) {
                Files.delete(renamed(path));
            }
            Files.write(path, original);
        }

        private static void append(Path path, byte[] original, byte value) throws IOException {
            byte[] changed = Arrays.copyOf(original, original.length + 1);
            changed[original.length] = value;
            Files.write(path, changed);
        }
    }

    static VerifiedSource accept(Path root, SourceManifest manifest) {
        var result = new SourceVerifier().verify(root, manifest);
        if (result instanceof SourceVerificationResult.Failure failure) {
            throw new AssertionError("Historical source verification failed: " + failure.failures().stream()
                    .map(f -> f.code() + " / " + f.path().map(p -> p.value()).orElse("<root>")).toList());
        }
        var source = ((SourceVerificationResult.Success) result).source();
        require(manifest.equals(source.manifest()), "Verified manifest differs");
        require(source.files().stream().map(f -> f.entry()).toList().equals(manifest.files()),
                "Verified inventory differs");
        require(source.entryPoint().path().equals(manifest.source().entryPath()), "Verified entry point differs");
        require(source.toString().equals("VerifiedSource[fileCount=" + manifest.files().size() + "]"),
                "Verified inventory diagnostic must contain metadata only");
        return source;
    }

    /** Independently remeasure bytes and verify strict decoding preserves them. */
    static void checkFile(Path root, VerifiedSource source, SourceFileEntry entry) throws IOException {
        byte[] raw = Files.readAllBytes(root.resolve(entry.path().value()));
        require(raw.length == entry.byteLength(), "Raw length differs: " + entry.path());
        require(sha256(raw).equals(entry.sha256().value()), "Raw SHA-256 differs: " + entry.path());
        var file = source.file(entry.path()).orElseThrow();
        require(file.toString().equals("VerifiedSourceFile[entry=" + entry + "]"),
                "Verified file diagnostic must contain metadata only: " + entry.path());
        byte[] snapshot = file.text().getBytes(StandardCharsets.US_ASCII);
        require(Arrays.equals(raw, snapshot), "Verified snapshot bytes differ: " + entry.path());
    }

    static void checkOriginal(Path root, SourceManifest manifest, VerifiedSource original) throws IOException {
        var current = accept(root, manifest);
        require(original.equals(current), "Original source snapshot changed");
        for (var entry : manifest.files()) {
            checkFile(root, current, entry);
        }
    }

    static void copy(Path original, Path destination, SourceManifest manifest) throws IOException {
        for (var entry : manifest.files()) {
            Files.copy(original.resolve(entry.path().value()), destination.resolve(entry.path().value()));
        }
    }

    static void repeatAndRelocate(Path root, Path destination, SourceManifest manifest, VerifiedSource original)
            throws IOException {
        var independentlyLoaded = HistoricalBaseline.loadReviewed();
        require(original.equals(accept(root, independentlyLoaded)), "Repeat verification differs");
        copy(root, destination, manifest);
        var relocated = accept(destination, independentlyLoaded);
        require(original.equals(relocated), "Relocated verification differs");
        require(original.hashCode() == relocated.hashCode(), "Relocated hash code differs");
    }

    static void reject(Path root, SourceManifest manifest, SourceFileEntry entry, SourceVerificationCode code) {
        var result = new SourceVerifier().verify(root, manifest);
        if (!(result instanceof SourceVerificationResult.Failure failure)) {
            throw new AssertionError("Expected rejection: " + entry.path() + " / " + code);
        }
        require(failure.failures().size() == 1, "Expected exactly one finding for " + entry.path());
        var finding = failure.failures().getFirst();
        require(finding.path().orElseThrow().equals(entry.path()) && finding.code() == code,
                "Unexpected finding for " + entry.path() + ": " + finding.code());
        // Assert the stable metadata-only formats without echoing a potentially unsafe detail on failure.
        boolean metadataOnly = switch (code) {
            case SOURCE_DIGEST_MISMATCH ->
                    finding.detail().matches("Expected SHA-256 [0-9a-f]{64}; actual [0-9a-f]{64}");
            case SOURCE_LENGTH_MISMATCH ->
                    finding.detail().matches("Expected [0-9]+ bytes; acquired (at least )?[0-9]+");
            case SOURCE_FILE_NOT_FOUND ->
                    finding.detail().equals("Missing directory entry at component 1");
            default -> false;
        };
        require(metadataOnly, "Unexpected diagnostic format: " + code + " / " + entry.path());
    }

    static void mutateAndRestore(Path root, Path destination, SourceManifest manifest, VerifiedSource original,
                                 SourceFileEntry entry, Mutation mutation) throws IOException {
        copy(root, destination, manifest);
        Path file = destination.resolve(entry.path().value());
        byte[] bytes = Files.readAllBytes(file);
        mutation.apply(file, bytes);
        reject(destination, manifest, entry, mutation.code);
        mutation.restore(file, bytes);
        require(original.equals(accept(destination, manifest)), "Restored inventory differs: " + entry.path());
    }

    static void rejectAlteredClaim(Path root, SourceManifest manifest, SourceFileEntry entry, boolean length) {
        var entries = new ArrayList<>(manifest.files());
        String digest = entry.sha256().value();
        String alteredDigest = (digest.charAt(0) == '0' ? '1' : '0') + digest.substring(1);
        var altered = length
                ? new SourceFileEntry(entry.path(), entry.byteLength() + 1, entry.sha256())
                : new SourceFileEntry(entry.path(), entry.byteLength(), new Sha256Digest(alteredDigest));
        entries.set(entries.indexOf(entry), altered);
        var edited = new SourceManifest(manifest.schemaVersion(), manifest.source(), entries);
        reject(root, edited, entry, length ? SOURCE_LENGTH_MISMATCH : SOURCE_DIGEST_MISMATCH);
    }
}
