package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Complete immutable in-memory snapshot, in manifest order rather than compilation order. */
public final class VerifiedSource {
    private final SourceManifest manifest;
    private final List<VerifiedSourceFile> files;
    private final Map<SourcePath, VerifiedSourceFile> byPath;

    VerifiedSource(SourceManifest manifest, List<VerifiedSourceFile> files) {
        this.manifest = Objects.requireNonNull(manifest, "manifest");
        this.files = List.copyOf(Objects.requireNonNull(files, "files"));
        if (!this.files.stream().map(VerifiedSourceFile::entry).toList().equals(manifest.files())) {
            throw new IllegalArgumentException("Verified inventory must exactly match the manifest in order");
        }
        byPath = this.files.stream().collect(Collectors.toUnmodifiableMap(VerifiedSourceFile::path, f -> f));
    }

    public SourceManifest manifest() {
        return manifest;
    }

    public List<VerifiedSourceFile> files() {
        return files;
    }

    /** Exact repository-relative lookup, independent of host filesystem case rules. */
    public Optional<VerifiedSourceFile> file(SourcePath path) {
        return Optional.ofNullable(byPath.get(Objects.requireNonNull(path, "path")));
    }

    public VerifiedSourceFile entryPoint() {
        return byPath.get(manifest.source().entryPath());
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof VerifiedSource source
                && manifest.equals(source.manifest) && files.equals(source.files);
    }

    @Override
    public int hashCode() {
        return Objects.hash(manifest, files);
    }

    @Override
    public String toString() {
        return "VerifiedSource[fileCount=" + files.size() + "]";
    }
}
