package com.acf.zork.parser.source.zil.export;

import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

public record GraphRelationship(GraphRelationshipId id, ArtifactOriginId origin, Kind kind,
                                GraphNodeId from, GraphNodeId to, ArtifactLocation.SpanLocation location,
                                List<GraphObservationId> support) {
    public enum Kind {
        DEPENDS_ON(GraphNode.Kind.DOCUMENT,GraphNode.Kind.DOCUMENT),
        DECLARES(GraphNode.Kind.DOCUMENT,GraphNode.Kind.DECLARATION),
        INTRODUCES(GraphNode.Kind.DECLARATION,GraphNode.Kind.SYMBOL),
        CONTAINS_REFERENCE(GraphNode.Kind.DOCUMENT,GraphNode.Kind.REFERENCE),
        RESOLVES_TO(GraphNode.Kind.REFERENCE,GraphNode.Kind.SYMBOL);
        private final GraphNode.Kind from, to;
        Kind(GraphNode.Kind from, GraphNode.Kind to) { this.from = from; this.to = to; }
        public GraphNode.Kind fromKind() { return from; }
        public GraphNode.Kind toKind() { return to; }
    }
    public GraphRelationship {
        Objects.requireNonNull(id); Objects.requireNonNull(origin); Objects.requireNonNull(kind);
        Objects.requireNonNull(from); Objects.requireNonNull(to); occurrence(location);
        support = sortedUnique(support);
        require(!support.isEmpty(), "Relationship requires supporting observation");
        require(id.equals(ArtifactKeys.relationship(origin,kind,from,to,location)), "Relationship identity mismatch");
    }
    public static GraphRelationship of(ArtifactOriginId origin, Kind kind, GraphNodeId from, GraphNodeId to,
                                       ArtifactLocation.SpanLocation location, List<GraphObservationId> support) {
        return new GraphRelationship(ArtifactKeys.relationship(origin,kind,from,to,location),origin,kind,from,to,location,support);
    }
    void charge(Budget b) {
        b.records(1); b.string(id.value()); b.string(kind.name()); b.links(2L + support.size());
        b.string(from.value()); b.string(to.value()); b.location(location); b.sort(support.size()); support.forEach(s -> b.string(s.value()));
    }
}
