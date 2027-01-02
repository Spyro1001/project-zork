package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.*;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import java.nio.charset.Charset;
import java.util.Map;
import java.util.Objects;

/** Projected identity: original arbitrary build option strings are never retained. */
public record ArtifactSourceIdentity(SourceRevision revision, int release, String serial,
                                     SourcePath entryPath, Charset encoding, Sha256Digest buildOptionsSha256) {
    public ArtifactSourceIdentity {
        // Reuse exact source value constraints without retaining original options.
        new ZilParseRequest(revision, release, serial, entryPath, encoding, new ZilBuildOptions(Map.of()));
        ArtifactValues.text(revision.repository()); ArtifactValues.text(serial); ArtifactValues.path(entryPath);
        Objects.requireNonNull(buildOptionsSha256);
    }
    public static Sha256Digest fingerprint(ZilBuildOptions options) {
        return ArtifactKeys.buildOptions(options);
    }
    void charge(ArtifactValues.Budget b) {
        b.records(1); b.string(revision.repository()); b.string(revision.revision().value());
        b.string(serial); b.path(entryPath); b.string(encoding.name()); b.string(buildOptionsSha256.value());
    }
}
