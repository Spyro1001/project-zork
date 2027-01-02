package com.acf.zork.parser.source.zil.export;

/** Distinct, versioned artifact-local identity. */
public record ArtifactDiagnosticId(String value) implements Comparable<ArtifactDiagnosticId> {
    public ArtifactDiagnosticId { ArtifactValues.id(value, "d1:"); }
    @Override public int compareTo(ArtifactDiagnosticId other) { return value.compareTo(other.value); }
}
