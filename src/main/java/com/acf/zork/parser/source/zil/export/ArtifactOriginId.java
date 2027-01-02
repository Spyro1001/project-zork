package com.acf.zork.parser.source.zil.export;

/** Distinct, versioned artifact-local identity. */
public record ArtifactOriginId(String value) implements Comparable<ArtifactOriginId> {
    public ArtifactOriginId { ArtifactValues.id(value, "o1:"); }
    @Override public int compareTo(ArtifactOriginId other) { return value.compareTo(other.value); }
}
