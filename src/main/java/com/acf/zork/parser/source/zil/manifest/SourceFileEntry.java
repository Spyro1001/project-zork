package com.acf.zork.parser.source.zil.manifest;

import com.acf.zork.parser.source.location.SourcePath;

import java.util.Objects;

/** Claimed identity of a repository-relative file's original, undecoded bytes. */
public record SourceFileEntry(SourcePath path, long byteLength, Sha256Digest sha256) {
    public SourceFileEntry {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(sha256, "sha256");
        if (byteLength < 0) {
            throw new IllegalArgumentException("Byte length must be nonnegative");
        }
    }
}
