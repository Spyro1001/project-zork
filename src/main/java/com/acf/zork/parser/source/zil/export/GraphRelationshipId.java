package com.acf.zork.parser.source.zil.export;

/** Distinct, versioned artifact-local identity. */
public record GraphRelationshipId(String value) implements Comparable<GraphRelationshipId> {
    public GraphRelationshipId { ArtifactValues.id(value, "g1r:"); }
    @Override public int compareTo(GraphRelationshipId other) { return value.compareTo(other.value); }
}
