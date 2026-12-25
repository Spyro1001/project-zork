package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;

/** Offline, stateless verification against an already constructed source manifest. */
public final class SourceVerifier {
    public static final int MAX_FILE_BYTES = 16 * 1024 * 1024;
    public static final long MAX_INVENTORY_BYTES = 128L * 1024 * 1024;

    public SourceVerificationResult verify(Path sourceRoot, SourceManifest manifest) {
        Objects.requireNonNull(sourceRoot, "sourceRoot");
        Objects.requireNonNull(manifest, "manifest");

        Path root;
        try {
            root = SourcePathResolver.root(sourceRoot);
        } catch (VerificationException exception) {
            return new SourceVerificationResult.Failure(List.of(exception.failure()));
        }

        // A preflight for the total eligible allocation budget. Individually oversized
        // entries are never acquired and receive independent file findings below.
        long remaining = MAX_INVENTORY_BYTES;
        for (var entry : manifest.files()) {
            long length = entry.byteLength();
            if (length <= MAX_FILE_BYTES) {
                if (length > remaining) {
                    return new SourceVerificationResult.Failure(List.of(SourceVerificationFailure.root(
                            SOURCE_INVENTORY_SIZE_LIMIT, "Declared eligible inventory exceeds " + MAX_INVENTORY_BYTES + " bytes")));
                }
                remaining -= length;
            }
        }

        var files = new ArrayList<VerifiedSourceFile>();
        var failures = new ArrayList<SourceVerificationFailure>();
        for (var entry : manifest.files()) {
            try {
                if (entry.byteLength() > MAX_FILE_BYTES) {
                    throw SourcePathResolver.fileFailure(SOURCE_FILE_SIZE_LIMIT, entry.path(),
                            "Declared byte length exceeds " + MAX_FILE_BYTES);
                }
                Path file = SourcePathResolver.resolve(root, entry.path());
                VerifiedSourceFile verified = SourceByteReader.read(file, entry, manifest.source().encoding());
                if (failures.isEmpty()) {
                    files.add(verified);
                }
            } catch (VerificationException exception) {
                failures.add(exception.failure());
                // Once success is impossible, retain no decoded source from this invocation.
                files.clear();
            }
        }
        return failures.isEmpty()
                ? new SourceVerificationResult.Success(new VerifiedSource(manifest, files))
                : new SourceVerificationResult.Failure(failures);
    }
}
