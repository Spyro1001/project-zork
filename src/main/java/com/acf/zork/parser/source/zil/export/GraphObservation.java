package com.acf.zork.parser.source.zil.export;

import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Typed, artifact-local claim of one original producer occurrence. These
 * claims are structurally checked, not independently verified by the model. */
public record GraphObservation(GraphObservationId id, ArtifactOriginId origin, Kind kind,
                               GraphNodeId from, Optional<GraphNodeId> to, ArtifactLocation location) {
    public enum Kind { DOCUMENT_ACCEPTED, DECLARATION_ACCEPTED, SYMBOL_INTRODUCED, DEPENDENCY_RESOLVED, REFERENCE_RESOLVED }
    public GraphObservation {
        Objects.requireNonNull(id); Objects.requireNonNull(origin); Objects.requireNonNull(kind);
        Objects.requireNonNull(from); Objects.requireNonNull(to); Objects.requireNonNull(location);
        require((kind == Kind.DOCUMENT_ACCEPTED) == to.isEmpty(), "Observation endpoint population mismatch");
        if (kind == Kind.DOCUMENT_ACCEPTED) require(location instanceof ArtifactLocation.DocumentLocation, "Document observation needs path");
        else occurrence(location);
        require(id.equals(ArtifactKeys.observation(origin,kind,from,to,location)), "Observation identity mismatch");
    }
    public static GraphObservation of(ArtifactOriginId origin, Kind kind, GraphNodeId from,
                                      Optional<GraphNodeId> to, ArtifactLocation location) {
        return new GraphObservation(ArtifactKeys.observation(origin,kind,from,to,location),origin,kind,from,to,location);
    }
    void charge(Budget b) {
        b.records(1); b.string(id.value()); b.string(kind.name()); b.links(1 + (to.isPresent() ? 1 : 0));
        b.string(from.value()); to.ifPresent(t -> b.string(t.value())); b.location(location);
    }
}
