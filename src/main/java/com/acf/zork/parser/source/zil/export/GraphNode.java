package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.semantic.DeclarationKind;
import com.acf.zork.parser.source.zil.semantic.SymbolDomain;
import com.acf.zork.parser.source.zil.semantic.SymbolEligibility;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Static-reference occurrence kinds only; no world state or source spellings. */
public sealed interface GraphNode permits GraphNode.DocumentNode, GraphNode.DeclarationNode,
        GraphNode.SymbolNode, GraphNode.ReferenceNode {
    enum Kind { DOCUMENT, DECLARATION, SYMBOL, REFERENCE }
    record Header(GraphNodeId id, ArtifactOriginId origin, ArtifactLocation location, List<GraphObservationId> support) {
        public Header {
            Objects.requireNonNull(id); Objects.requireNonNull(origin); Objects.requireNonNull(location);
            support = sortedUnique(support);
            require(!support.isEmpty(), "Node requires supporting observation");
        }
    }
    Header header();
    Kind kind();
    default GraphNodeId id() { return header().id(); }
    default ArtifactOriginId origin() { return header().origin(); }
    default ArtifactLocation location() { return header().location(); }
    default List<GraphObservationId> support() { return header().support(); }

    record DocumentNode(Header header) implements GraphNode {
        public DocumentNode {
            Objects.requireNonNull(header);
            require(header.location() instanceof ArtifactLocation.DocumentLocation, "Document must identify original path");
            matches(header, Kind.DOCUMENT, Optional.empty(), Optional.empty());
        }
        @Override public Kind kind() { return Kind.DOCUMENT; }
    }
    record DeclarationNode(Header header, DeclarationKind declarationKind) implements GraphNode {
        public DeclarationNode {
            Objects.requireNonNull(header); Objects.requireNonNull(declarationKind); occurrence(header.location());
            matches(header, Kind.DECLARATION, Optional.empty(), Optional.of(declarationKind.name()));
        }
        @Override public Kind kind() { return Kind.DECLARATION; }
    }
    record SymbolNode(Header header, GraphNodeId declaration, SymbolDomain domain, SymbolEligibility eligibility) implements GraphNode {
        public SymbolNode {
            Objects.requireNonNull(header); Objects.requireNonNull(declaration); Objects.requireNonNull(domain); Objects.requireNonNull(eligibility); occurrence(header.location());
            matches(header, Kind.SYMBOL, Optional.of(declaration), Optional.of(domain.name()));
        }
        @Override public Kind kind() { return Kind.SYMBOL; }
    }
    record ReferenceNode(Header header, SymbolDomain domain) implements GraphNode {
        public ReferenceNode {
            Objects.requireNonNull(header); Objects.requireNonNull(domain); occurrence(header.location());
            matches(header, Kind.REFERENCE, Optional.empty(), Optional.of(domain.name()));
        }
        @Override public Kind kind() { return Kind.REFERENCE; }
    }
    static GraphNodeId documentId(ArtifactOriginId origin, ArtifactLocation.DocumentLocation location) {
        return ArtifactKeys.node(origin,Kind.DOCUMENT,location,Optional.empty(),Optional.empty());
    }
    static GraphNodeId declarationId(ArtifactOriginId origin, ArtifactLocation.SpanLocation location, DeclarationKind kind) {
        return ArtifactKeys.node(origin,Kind.DECLARATION,location,Optional.empty(),Optional.of(kind.name()));
    }
    static GraphNodeId symbolId(ArtifactOriginId origin, ArtifactLocation.SpanLocation location, GraphNodeId owner, SymbolDomain domain) {
        return ArtifactKeys.node(origin,Kind.SYMBOL,location,Optional.of(owner),Optional.of(domain.name()));
    }
    static GraphNodeId referenceId(ArtifactOriginId origin, ArtifactLocation.SpanLocation location, SymbolDomain domain) {
        return ArtifactKeys.node(origin,Kind.REFERENCE,location,Optional.empty(),Optional.of(domain.name()));
    }
    private static void matches(Header h, Kind k, Optional<GraphNodeId> owner, Optional<String> classification) {
        require(h.id().equals(ArtifactKeys.node(h.origin(),k,h.location(),owner,classification)), "Node identity mismatch");
    }
    default void charge(Budget b) {
        b.records(2); b.string(id().value()); b.string(kind().name()); b.location(location());
        b.links(support().size()); b.sort(support().size()); support().forEach(s -> b.string(s.value()));
        switch (this) {
            case DocumentNode ignored -> { }
            case DeclarationNode d -> b.string(d.declarationKind().name());
            case SymbolNode s -> { b.links(1); b.string(s.declaration().value()); b.string(s.domain().name()); b.string(s.eligibility().name()); }
            case ReferenceNode r -> b.string(r.domain().name());
        }
    }
}
