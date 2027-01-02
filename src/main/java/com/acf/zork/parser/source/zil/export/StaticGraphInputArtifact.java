package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.completeness.CoverageProfileIdentity;
import com.acf.zork.parser.source.zil.semantic.DeclarationKind;
import com.acf.zork.parser.source.zil.semantic.SymbolEligibility;
import java.util.*;
import static com.acf.zork.parser.source.zil.export.ArtifactValues.*;

/** Immutable static-reference graph model. This factory checks only supplied
 * claims and must not serve as a replacement for the later producer gate. */
public final class StaticGraphInputArtifact implements Artifact {
    private final ArtifactHeader header;
    private final GraphEligibilityClaim eligibilityClaim;
    private final GraphPopulation population;
    private final List<GraphNode> nodes;
    private final List<GraphRelationship> relationships;
    private final List<GraphObservation> observations;

    private StaticGraphInputArtifact(ArtifactHeader header, GraphEligibilityClaim eligibilityClaim, GraphPopulation population,
                                     List<GraphNode> nodes, List<GraphRelationship> relationships, List<GraphObservation> observations) {
        this.header = header; this.eligibilityClaim = eligibilityClaim; this.population = population;
        this.nodes = nodes; this.relationships = relationships; this.observations = observations;
    }
    public static StaticGraphInputArtifact of(ArtifactHeader header, GraphEligibilityClaim eligibilityClaim, GraphPopulation population,
                                             List<GraphNode> nodes, List<GraphRelationship> relationships, List<GraphObservation> observations) {
        return of(header,eligibilityClaim,population,nodes,relationships,observations,ArtifactModelLimits.DEFAULT);
    }
    public static StaticGraphInputArtifact of(ArtifactHeader header, GraphEligibilityClaim eligibilityClaim, GraphPopulation population,
                                             List<GraphNode> nodes, List<GraphRelationship> relationships, List<GraphObservation> observations,
                                             ArtifactModelLimits limits) {
        var b = new Budget(limits);
        var origins = Objects.requireNonNull(header).validate(ArtifactKind.STATIC_GRAPH_INPUT,b);
        Objects.requireNonNull(eligibilityClaim); Objects.requireNonNull(population);
        require(origins.size() == 1, "Graph requires exactly one evidence origin");
        var origin = header.origins().getFirst();
        require(origin.fullyIdentified() && origin.coverageProfile().filter(CoverageProfileIdentity.INITIAL::equals).isPresent()
                && origin.evidenceSha256().filter(eligibilityClaim.evidenceSha256()::equals).isPresent(),
                "Graph requires coherent established origin and matching claimed eligibility");
        b.records(3); ArtifactEvidence.chargePolicy(eligibilityClaim.policy(),b); b.string(eligibilityClaim.evidenceSha256().value());
        b.string(eligibilityClaim.coverage().execution().name()); b.string(eligibilityClaim.coverage().coverage().name());
        b.string(eligibilityClaim.reviewExecution().name()); b.string(eligibilityClaim.evaluationExecution().name());
        b.string(eligibilityClaim.eligibility().name());
        b.nodes(nodes.size()); b.relationships(relationships.size());
        b.records((long)nodes.size()+relationships.size()+observations.size());
        b.sort(nodes.size()); b.sort(relationships.size()); b.sort(observations.size());
        require(population.nodeCount() == nodes.size() && population.relationshipCount() == relationships.size(), "Graph totals do not conserve supplied population");
        for (var n : nodes) { ArtifactHeader.origin(origins,n.origin(),b); n.charge(b); }
        for (var r : relationships) { ArtifactHeader.origin(origins,r.origin(),b); r.charge(b); }
        for (var o : observations) { ArtifactHeader.origin(origins,o.origin(),b); o.charge(b); }
        var order = ArtifactHeader.locationOrder(origin);
        var ns = sortedUnique(nodes, GraphNode::id,
                Comparator.comparing(GraphNode::location,order).thenComparing(n -> n.kind().name()).thenComparing(GraphNode::id));
        var rs = sortedUnique(relationships, GraphRelationship::id,
                Comparator.comparing(GraphRelationship::location,order).thenComparing(r -> r.kind().name()).thenComparing(GraphRelationship::id));
        var os = sortedUnique(observations, GraphObservation::id,
                Comparator.comparing(GraphObservation::location,order).thenComparing(o -> o.kind().name()).thenComparing(GraphObservation::id));
        new GraphValidation(origin,population,ns,rs,os,b).validate();
        return new StaticGraphInputArtifact(header,eligibilityClaim,population,ns,rs,os);
    }
    @Override public ArtifactHeader header() { return header; }
    public GraphEligibilityClaim eligibilityClaim() { return eligibilityClaim; }
    public GraphPopulation population() { return population; }
    public List<GraphNode> nodes() { return nodes; }
    public List<GraphRelationship> relationships() { return relationships; }
    public List<GraphObservation> observations() { return observations; }
    @Override public boolean equals(Object other) {
        return other instanceof StaticGraphInputArtifact a && header.equals(a.header) && eligibilityClaim.equals(a.eligibilityClaim)
                && population.equals(a.population) && nodes.equals(a.nodes) && relationships.equals(a.relationships) && observations.equals(a.observations);
    }
    @Override public int hashCode() { return Objects.hash(header,eligibilityClaim,population,nodes,relationships,observations); }

    private static final class GraphValidation {
        private record Coordinate(SourcePath path, int expressionIndex) {}
        private record SymbolCoordinate(GraphNodeId owner, com.acf.zork.parser.source.location.SourceSpan span) {}
        private final ArtifactOrigin origin;
        private final GraphPopulation population;
        private final List<GraphNode> nodes;
        private final List<GraphRelationship> relations;
        private final Map<GraphNodeId,GraphNode> byNode;
        private final Map<GraphObservationId,GraphObservation> byObservation;
        private final Budget b;
        private final Set<GraphObservationId> used = new HashSet<>();
        private final Map<SourcePath,GraphNodeId> docs = new HashMap<>();
        private final Map<GraphNodeId,GraphRelationship> declared = new HashMap<>(), introduced = new HashMap<>(),
                contained = new HashMap<>(), resolves = new HashMap<>();
        private final Map<GraphNodeId,Integer> symbolCounts = new HashMap<>();
        private final Map<GraphNodeId,List<GraphRelationship>> dependencies = new HashMap<>();
        private final Set<Coordinate> topLevel = new HashSet<>();
        private final Map<SourcePath,List<ArtifactLocation.SpanLocation>> topLevelSpans = new HashMap<>();
        private final Set<SymbolCoordinate> symbolSites = new HashSet<>();
        GraphValidation(ArtifactOrigin origin, GraphPopulation population, List<GraphNode> nodes,
                        List<GraphRelationship> relations, List<GraphObservation> observations, Budget b) {
            this.origin = origin; this.population = population; this.nodes = nodes; this.relations = relations; this.b = b;
            byNode = index(nodes,GraphNode::id); byObservation = index(observations,GraphObservation::id);
        }
        void validate() {
            long d=0,a=0,s=0,r=0,i=0;
            for (var n : nodes) {
                b.work(1);
                switch (n) {
                    case GraphNode.DocumentNode doc -> {
                        d++; var path = doc.location().path().orElseThrow();
                        require(docs.putIfAbsent(path,doc.id()) == null, "Duplicate document occurrence");
                        dependencies.put(doc.id(),new ArrayList<>());
                    }
                    case GraphNode.DeclarationNode decl -> { a++; admitTopLevel(occurrence(decl.location())); }
                    case GraphNode.SymbolNode symbol -> {
                        s++; require(symbolSites.add(new SymbolCoordinate(symbol.declaration(),occurrence(symbol.location()).span())),
                                "Duplicate introduced symbol occurrence");
                    }
                    case GraphNode.ReferenceNode ignored -> r++;
                }
            }
            var scope = origin.scope().orElseThrow();
            require(docs.keySet().equals(new HashSet<>(scope.reachableDocuments())), "Graph documents differ from scope");
            for (var rel : relations) {
                b.work(1); var from = byNode.get(rel.from()); var to = byNode.get(rel.to());
                require(from != null && to != null && from.kind() == rel.kind().fromKind()
                        && to.kind() == rel.kind().toKind(), "Relationship endpoint missing or incompatible");
                switch (rel.kind()) {
                    case DEPENDS_ON -> {
                        i++; require(rel.location().path().equals(from.location().path()), "Include occurrence belongs to another document");
                        admitTopLevel(rel.location()); dependencies.get(rel.from()).add(rel);
                        match(rel.support(),GraphObservation.Kind.DEPENDENCY_RESOLVED,rel.from(),Optional.of(rel.to()),rel.location());
                    }
                    case DECLARES -> {
                        require(rel.location().equals(to.location()) && from.location().path().equals(to.location().path()), "Declaration document mismatch");
                        unique(declared,rel.to(),rel);
                        match(rel.support(),GraphObservation.Kind.DECLARATION_ACCEPTED,rel.from(),Optional.of(rel.to()),rel.location());
                    }
                    case INTRODUCES -> {
                        var owner = (GraphNode.DeclarationNode)from; var symbol = (GraphNode.SymbolNode)to;
                        require(symbol.declaration().equals(owner.id()) && owner.declarationKind().domain() == symbol.domain()
                                && rel.location().equals(symbol.location()) && within(occurrence(owner.location()),rel.location()),
                                "Introduced symbol has incompatible owner, domain or provenance");
                        unique(introduced,rel.to(),rel); symbolCounts.merge(rel.from(),1,Integer::sum);
                        match(rel.support(),GraphObservation.Kind.SYMBOL_INTRODUCED,rel.from(),Optional.of(rel.to()),rel.location());
                    }
                    case CONTAINS_REFERENCE -> {
                        require(rel.location().equals(to.location()) && from.location().path().equals(to.location().path()), "Reference document mismatch");
                        unique(contained,rel.to(),rel);
                    }
                    case RESOLVES_TO -> {
                        var reference = (GraphNode.ReferenceNode)from; var symbol = (GraphNode.SymbolNode)to;
                        require(reference.domain() == symbol.domain() && symbol.eligibility() == SymbolEligibility.ORDINARY
                                && rel.location().equals(reference.location()), "Reference resolution domain or occurrence mismatch");
                        unique(resolves,rel.from(),rel);
                        match(rel.support(),GraphObservation.Kind.REFERENCE_RESOLVED,rel.from(),Optional.of(rel.to()),rel.location());
                    }
                }
            }
            require(population.equals(new GraphPopulation(d,a,s,r,i)), "Graph occurrence categories do not conserve supplied population");
            for (var n : nodes) {
                b.work(1);
                switch (n) {
                    case GraphNode.DocumentNode doc -> match(doc.support(),GraphObservation.Kind.DOCUMENT_ACCEPTED,doc.id(),Optional.empty(),doc.location());
                    case GraphNode.DeclarationNode decl -> {
                        var edge = declared.get(decl.id()); require(edge != null, "Declaration lacks owning document");
                        int count = symbolCounts.getOrDefault(decl.id(),0);
                        require(decl.declarationKind() == DeclarationKind.DIRECTIONS ? count > 0 : count == 1, "Incorrect declaration symbol population");
                        match(decl.support(),GraphObservation.Kind.DECLARATION_ACCEPTED,edge.from(),Optional.of(decl.id()),decl.location());
                    }
                    case GraphNode.SymbolNode symbol -> {
                        var edge = introduced.get(symbol.id()); require(edge != null, "Symbol lacks introducing declaration");
                        match(symbol.support(),GraphObservation.Kind.SYMBOL_INTRODUCED,edge.from(),Optional.of(symbol.id()),symbol.location());
                    }
                    case GraphNode.ReferenceNode ref -> {
                        var owner = contained.get(ref.id()); var target = resolves.get(ref.id());
                        require(owner != null && target != null, "Reference lacks owning document or resolved target");
                        match(ref.support(),GraphObservation.Kind.REFERENCE_RESOLVED,ref.id(),Optional.of(target.to()),ref.location());
                        match(owner.support(),GraphObservation.Kind.REFERENCE_RESOLVED,ref.id(),Optional.of(target.to()),ref.location());
                    }
                }
            }
            for (var spans : topLevelSpans.values()) {
                b.sort(spans.size());
                spans.sort(Comparator.comparingInt(x -> x.expressionIndex().orElseThrow()));
                int previousEnd = -1;
                for (var at : spans) {
                    b.work(1);
                    require(at.span().start().offset() >= previousEnd, "Top-level expression order contradicts source offsets");
                    previousEnd = at.span().end().offset();
                }
            }
            require(used.size() == byObservation.size(), "Unreferenced or contradictory graph observation");
            topology(scope.reachableDocuments());
        }
        private void admitTopLevel(ArtifactLocation.SpanLocation at) {
            require(topLevel.add(new Coordinate(at.span().sourcePath(),at.expressionIndex().orElseThrow())), "Duplicate top-level occurrence");
            topLevelSpans.computeIfAbsent(at.span().sourcePath(), key -> new ArrayList<>()).add(at);
        }
        private static boolean within(ArtifactLocation.SpanLocation owner, ArtifactLocation.SpanLocation child) {
            return owner.expressionIndex().equals(child.expressionIndex()) && owner.path().equals(child.path())
                    && owner.span().start().offset() <= child.span().start().offset()
                    && owner.span().end().offset() >= child.span().end().offset();
        }
        private static void unique(Map<GraphNodeId,GraphRelationship> map, GraphNodeId id, GraphRelationship relation) {
            require(map.putIfAbsent(id,relation) == null, "Duplicate ownership or resolution relationship");
        }
        private void match(List<GraphObservationId> ids, GraphObservation.Kind kind, GraphNodeId from,
                           Optional<GraphNodeId> to, ArtifactLocation location) {
            for (var id : ids) {
                b.work(1); var o = byObservation.get(id);
                require(o != null && o.kind() == kind && o.from().equals(from) && o.to().equals(to)
                        && o.location().equals(location), "Graph observation does not support its occurrence");
                used.add(id);
            }
        }
        private void topology(List<SourcePath> discovery) {
            var indegree = new HashMap<GraphNodeId,Integer>();
            dependencies.keySet().forEach(id -> indegree.put(id,0));
            for (var edges : dependencies.values()) {
                b.sort(edges.size());
                edges.sort(Comparator.comparingInt(x -> x.location().expressionIndex().orElseThrow()));
                int previousEnd = -1;
                for (var edge : edges) {
                    b.work(1); require(edge.location().span().start().offset() >= previousEnd, "Include order contradicts source offsets");
                    previousEnd = edge.location().span().end().offset();
                    indegree.compute(edge.to(),(id,count) -> Math.incrementExact(count));
                }
            }
            var root = docs.get(discovery.getFirst());
            require(indegree.get(root) == 0, "Entry has incoming dependency");
            var queue = new ArrayDeque<GraphNodeId>(); queue.add(root); int visited = 0;
            while (!queue.isEmpty()) {
                var node = queue.removeFirst(); b.work(1); visited++;
                for (var edge : dependencies.get(node)) {
                    b.work(1); if (indegree.compute(edge.to(),(id,count) -> count-1) == 0) queue.addLast(edge.to());
                }
            }
            require(visited == docs.size(), "Document dependency graph contains a cycle or disconnected document");
            var seen = new HashSet<GraphNodeId>(); seen.add(root);
            var stack = new ArrayDeque<Iterator<GraphRelationship>>(); stack.push(dependencies.get(root).iterator());
            int next = 1;
            while (!stack.isEmpty()) {
                b.work(1); var current = stack.peek();
                if (!current.hasNext()) { stack.pop(); continue; }
                var target = current.next().to();
                if (seen.add(target)) {
                    require(next < discovery.size() && docs.get(discovery.get(next)).equals(target), "Incorrect first-discovery document order");
                    next++; stack.push(dependencies.get(target).iterator());
                }
            }
            require(next == discovery.size(), "Discovery scope does not match graph");
        }
    }
}
