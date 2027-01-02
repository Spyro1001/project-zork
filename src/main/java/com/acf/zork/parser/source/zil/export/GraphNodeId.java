package com.acf.zork.parser.source.zil.export;

/** Distinct, versioned artifact-local identity. */
public record GraphNodeId(String value) implements Comparable<GraphNodeId> {
    public GraphNodeId { ArtifactValues.id(value, "g1n:"); }
    @Override public int compareTo(GraphNodeId other) { return value.compareTo(other.value); }
}
