package com.acf.zork.parser.source.zil.export;

/** Distinct, versioned artifact-local identity. */
public record GraphObservationId(String value) implements Comparable<GraphObservationId> {
    public GraphObservationId { ArtifactValues.id(value, "g1o:"); }
    @Override public int compareTo(GraphObservationId other) { return value.compareTo(other.value); }
}
