package com.acf.zork.parser.source;

/** Claimed provenance; the source loader must verify it before authoritative export. */
public record SourceRevision(String repository, String revision) {
    public SourceRevision {
        if (repository.isBlank() || revision.isBlank()) {
            throw new IllegalArgumentException("Repository and revision must not be blank");
        }
    }
}
