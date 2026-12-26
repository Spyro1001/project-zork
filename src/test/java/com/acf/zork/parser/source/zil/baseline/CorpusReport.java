package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.ImportIdentity;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** A completed three-pass characterization, not a compatibility certification. */
record CorpusReport(SourceManifest manifest, ToolIdentity tool, Sha256Digest manifestSha256,
                    List<CorpusFileReport> files) {
    static final int SCHEMA_VERSION = 1;
    static final int PASSES = 3;
    enum Status { COMPLETE_WITH_ERRORS, COMPLETE_WITHOUT_ERRORS }

    CorpusReport {
        Objects.requireNonNull(manifest);
        Objects.requireNonNull(tool);
        Objects.requireNonNull(manifestSha256);
        files = List.copyOf(files).stream()
                .sorted(Comparator.comparing(f -> f.entry().path().value())).toList();
        if (!files.stream().map(CorpusFileReport::entry).toList().equals(manifest.files())) {
            throw new IllegalArgumentException("Report inventory differs from manifest");
        }
    }

    ImportIdentity identity() { return new ImportIdentity(manifest.source(), tool); }
    long acceptedFiles() { return files.stream().filter(CorpusFileReport::documentAccepted).count(); }
    long rejectedFiles() { return files.size() - acceptedFiles(); }
    long rawBytes() { return files.stream().mapToLong(f -> f.entry().byteLength()).sum(); }
    long decodedUtf16Length() { return files.stream().mapToLong(CorpusFileReport::decodedUtf16Length).sum(); }
    long tokensIncludingEof() { return files.stream().mapToLong(CorpusFileReport::tokensIncludingEof).sum(); }
    Stream<CorpusDiagnostic> diagnostics() { return files.stream().flatMap(f -> f.diagnostics().stream()); }
    Status status() {
        return rejectedFiles() == 0 ? Status.COMPLETE_WITHOUT_ERRORS : Status.COMPLETE_WITH_ERRORS;
    }
}
