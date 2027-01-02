package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.review.*;
import com.acf.zork.parser.source.zil.semantic.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.export.ArtifactFixtures.*;

class StaticGraphInputArtifactTest {
    private static final ArtifactOriginId ORIGIN = origin().id();
    private static final GraphEligibilityClaim CLAIM = new GraphEligibilityClaim(StrictStaticReferencePolicy.ID,DIGEST,COVERAGE,
            EvaluationExecutionStatus.COMPLETE,true,EvaluationExecutionStatus.COMPLETE,EligibilityStatus.ELIGIBLE);
    private static final GraphPopulation POP = new GraphPopulation(2,1,2,1,2);
    static final class Fixture {
        final List<GraphNode> nodes = new ArrayList<>();
        final List<GraphRelationship> edges = new ArrayList<>();
        final List<GraphObservation> observations = new ArrayList<>();
        final GraphNodeId root,child,decl,symbol,other,ref;
        Fixture() {
            root=document(ROOT); child=document(CHILD);
            include(root,child,at(ROOT,0,0,5)); include(root,child,at(ROOT,1,10,15));
            var dl=at(ROOT,2,20,70); decl=GraphNode.declarationId(ORIGIN,dl,DeclarationKind.DIRECTIONS);
            var de=observe(GraphObservation.Kind.DECLARATION_ACCEPTED,root,Optional.of(decl),dl);
            nodes.add(new GraphNode.DeclarationNode(header(decl,dl,de),DeclarationKind.DIRECTIONS));
            edge(GraphRelationship.Kind.DECLARES,root,decl,dl,de);
            symbol=symbol(at(ROOT,2,25,29)); other=symbol(at(ROOT,2,32,36));
            var rl=at(CHILD,0,5,9); ref=GraphNode.referenceId(ORIGIN,rl,SymbolDomain.DIRECTION);
            var re=observe(GraphObservation.Kind.REFERENCE_RESOLVED,ref,Optional.of(symbol),rl);
            nodes.add(new GraphNode.ReferenceNode(header(ref,rl,re),SymbolDomain.DIRECTION));
            edge(GraphRelationship.Kind.CONTAINS_REFERENCE,child,ref,rl,re);
            edge(GraphRelationship.Kind.RESOLVES_TO,ref,symbol,rl,re);
        }
        GraphNodeId document(SourcePath p) {
            var location=new ArtifactLocation.DocumentLocation(p); var id=GraphNode.documentId(ORIGIN,location);
            var o=observe(GraphObservation.Kind.DOCUMENT_ACCEPTED,id,Optional.empty(),location);
            nodes.add(new GraphNode.DocumentNode(header(id,location,o))); return id;
        }
        GraphNodeId symbol(ArtifactLocation.SpanLocation at) {
            var id=GraphNode.symbolId(ORIGIN,at,decl,SymbolDomain.DIRECTION);
            var o=observe(GraphObservation.Kind.SYMBOL_INTRODUCED,decl,Optional.of(id),at);
            nodes.add(new GraphNode.SymbolNode(header(id,at,o),decl,SymbolDomain.DIRECTION,SymbolEligibility.ORDINARY));
            edge(GraphRelationship.Kind.INTRODUCES,decl,id,at,o); return id;
        }
        void include(GraphNodeId from,GraphNodeId to,ArtifactLocation.SpanLocation at) {
            var o=observe(GraphObservation.Kind.DEPENDENCY_RESOLVED,from,Optional.of(to),at);
            edge(GraphRelationship.Kind.DEPENDS_ON,from,to,at,o);
        }
        GraphObservationId observe(GraphObservation.Kind k,GraphNodeId from,Optional<GraphNodeId> to,ArtifactLocation at) {
            var o=GraphObservation.of(ORIGIN,k,from,to,at); observations.add(o); return o.id();
        }
        GraphNode.Header header(GraphNodeId id,ArtifactLocation at,GraphObservationId o) {
            return new GraphNode.Header(id,ORIGIN,at,List.of(o));
        }
        void edge(GraphRelationship.Kind k,GraphNodeId from,GraphNodeId to,ArtifactLocation.SpanLocation at,GraphObservationId o) {
            edges.add(GraphRelationship.of(ORIGIN,k,from,to,at,List.of(o)));
        }
        StaticGraphInputArtifact build() { return build(POP); }
        StaticGraphInputArtifact build(GraphPopulation p) {
            return StaticGraphInputArtifact.of(ArtifactFixtures.header(ArtifactKind.STATIC_GRAPH_INPUT),CLAIM,p,nodes,edges,observations);
        }
        GraphRelationship first(GraphRelationship.Kind kind) { return edges.stream().filter(x -> x.kind()==kind).findFirst().orElseThrow(); }
        void replace(GraphRelationship old,GraphRelationship replacement) { edges.set(edges.indexOf(old),replacement); }
    }
    @Test void validGraphReconcilesEveryPopulation() {
        var f=new Fixture(); var g=f.build();
        assertEquals(6,g.nodes().size()); assertEquals(7,g.relationships().size()); assertEquals(8,g.observations().size());
        assertEquals(2L,g.relationships().stream().filter(r -> r.kind()==GraphRelationship.Kind.DEPENDS_ON).count());
        assertEquals(2L,g.nodes().stream().filter(n -> n.kind()==GraphNode.Kind.SYMBOL).count());
        assertEquals(POP,g.population());
    }
    @Test void permutedInputHasCanonicalValueAndHash() {
        var f=new Fixture(); var a=f.build();
        Collections.reverse(f.nodes); Collections.reverse(f.edges); Collections.reverse(f.observations);
        var b=f.build(); assertEquals(a,b); assertEquals(a.hashCode(),b.hashCode());
        assertEquals(ROOT,a.nodes().getFirst().location().path().orElseThrow());
    }
    @Test void deepImmutableAfterCallerMutatesLists() {
        var f=new Fixture(); var a=f.build();
        f.nodes.clear(); f.edges.clear(); f.observations.clear();
        assertEquals(new Fixture().build(),a);
        assertThrows(UnsupportedOperationException.class, () -> a.nodes().clear());
        assertThrows(UnsupportedOperationException.class, () -> a.relationships().clear());
        assertThrows(UnsupportedOperationException.class, () -> a.observations().clear());
        assertThrows(UnsupportedOperationException.class, () -> a.nodes().getFirst().support().clear());
    }
    @Test void graphRequiresOneFullyIdentifiedOrigin() {
        var f=new Fixture();
        var h=new ArtifactHeader(ArtifactKind.STATIC_GRAPH_INPUT,1,List.of(unknown(),origin()));
        assertThrows(IllegalArgumentException.class, () -> StaticGraphInputArtifact.of(h,CLAIM,POP,f.nodes,f.edges,f.observations));
        var partial=new ArtifactHeader(ArtifactKind.STATIC_GRAPH_INPUT,1,List.of(unknown()));
        assertThrows(IllegalArgumentException.class, () -> StaticGraphInputArtifact.of(partial,CLAIM,POP,f.nodes,f.edges,f.observations));
    }
    @Test void reportedEligibilityIsNotOptionalOrContradictory() {
        assertThrows(IllegalArgumentException.class, () -> new GraphEligibilityClaim(StrictStaticReferencePolicy.ID,DIGEST,COVERAGE,EvaluationExecutionStatus.COMPLETE,false,
                EvaluationExecutionStatus.COMPLETE,EligibilityStatus.ELIGIBLE));
        assertThrows(IllegalArgumentException.class, () -> new GraphEligibilityClaim(StrictStaticReferencePolicy.ID,DIGEST,COVERAGE,EvaluationExecutionStatus.COMPLETE,true,
                EvaluationExecutionStatus.COMPLETE,EligibilityStatus.BLOCKED));
    }
    @Test void graphPopulationCannotOverflow() {
        assertThrows(IllegalArgumentException.class, () -> new GraphPopulation(Long.MAX_VALUE,1,0,0,0));
        assertThrows(IllegalArgumentException.class, () -> new GraphPopulation(1,0,0,Long.MAX_VALUE/2+1,0));
        assertThrows(IllegalArgumentException.class, () -> new GraphPopulation(0,0,0,0,0));
    }
    @Test void graphCountsMustMatchActualKinds() {
        assertThrows(IllegalArgumentException.class, () -> new Fixture().build(new GraphPopulation(2,2,1,1,2)));
    }
    @Test void relationshipIdentityIncludesOccurrence() {
        var f=new Fixture(); var includes=f.edges.stream().filter(r -> r.kind()==GraphRelationship.Kind.DEPENDS_ON).toList();
        assertEquals(includes.get(0).from(),includes.get(1).from());
        assertEquals(includes.get(0).to(),includes.get(1).to());
        assertNotEquals(includes.get(0).id(),includes.get(1).id());
        var a=includes.getFirst();
        assertThrows(IllegalArgumentException.class, () -> new GraphRelationship(includes.getLast().id(),a.origin(),a.kind(),a.from(),a.to(),a.location(),a.support()));
    }
    @Test void duplicateNodesAndEdgesRejected() {
        var f=new Fixture(); f.nodes.set(1,f.nodes.getFirst()); assertThrows(IllegalArgumentException.class,f::build);
        var g=new Fixture(); g.edges.set(1,g.edges.getFirst()); assertThrows(IllegalArgumentException.class,g::build);
    }
    @Test void missingEndpointRejected() {
        var f=new Fixture(); var a=f.first(GraphRelationship.Kind.RESOLVES_TO);
        var missing=GraphNode.documentId(ORIGIN,new ArtifactLocation.DocumentLocation(UNUSED));
        f.replace(a,GraphRelationship.of(ORIGIN,a.kind(),a.from(),missing,a.location(),a.support()));
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void incompatibleEndpointKindRejected() {
        var f=new Fixture(); var a=f.first(GraphRelationship.Kind.RESOLVES_TO);
        f.replace(a,GraphRelationship.of(ORIGIN,a.kind(),a.from(),f.child,a.location(),a.support()));
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void supportMustMatchTypedOccurrence() {
        var f=new Fixture(); var a=f.first(GraphRelationship.Kind.RESOLVES_TO);
        f.replace(a,GraphRelationship.of(ORIGIN,a.kind(),a.from(),f.other,a.location(),a.support()));
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void missingSupportRejected() {
        var f=new Fixture(); f.observations.removeLast();
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void orphanObservationRejected() {
        var f=new Fixture(); f.observe(GraphObservation.Kind.DOCUMENT_ACCEPTED,GraphNode.documentId(ORIGIN,new ArtifactLocation.DocumentLocation(UNUSED)),
                Optional.empty(),new ArtifactLocation.DocumentLocation(UNUSED));
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void wrongOwnerRejected() {
        var f=new Fixture(); var a=f.first(GraphRelationship.Kind.CONTAINS_REFERENCE);
        f.replace(a,GraphRelationship.of(ORIGIN,a.kind(),f.root,a.to(),a.location(),a.support()));
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void reviewRequiredSymbolCannotResolveOrdinaryReference() {
        var f=new Fixture();
        for (int i=0;i<f.nodes.size();i++) if (f.nodes.get(i) instanceof GraphNode.SymbolNode s && s.id().equals(f.symbol))
            f.nodes.set(i,new GraphNode.SymbolNode(s.header(),s.declaration(),s.domain(),SymbolEligibility.REVIEW_REQUIRED));
        assertThrows(IllegalArgumentException.class,f::build);
    }
    @Test void cyclicDependenciesRejected() {
        var f=new Fixture(); f.include(f.child,f.root,at(CHILD,1,20,25));
        assertThrows(IllegalArgumentException.class, () -> f.build(new GraphPopulation(2,1,2,1,3)));
    }
    @Test void disconnectedDocumentRejected() {
        var f=new Fixture();
        var dropped=f.edges.stream().filter(r -> r.kind()==GraphRelationship.Kind.DEPENDS_ON).toList();
        f.edges.removeAll(dropped); f.observations.removeIf(o -> o.kind()==GraphObservation.Kind.DEPENDENCY_RESOLVED);
        assertThrows(IllegalArgumentException.class, () -> f.build(new GraphPopulation(2,1,2,1,0)));
    }
    private static StaticGraphInputArtifact dependencyOnly(List<SourcePath> discovery) {
        var scope=new ArtifactScope(1,SOURCE,FILES,discovery,Optional.of(List.of()),List.of());
        var origin=origin(scope); var id=origin.id();
        var nodes=new ArrayList<GraphNode>(); var edges=new ArrayList<GraphRelationship>();
        var observations=new ArrayList<GraphObservation>(); var ids=new HashMap<SourcePath,GraphNodeId>();
        for (var path : List.of(ROOT,CHILD,UNUSED)) {
            var location=new ArtifactLocation.DocumentLocation(path); var node=GraphNode.documentId(id,location);
            var observation=GraphObservation.of(id,GraphObservation.Kind.DOCUMENT_ACCEPTED,node,Optional.empty(),location);
            observations.add(observation); ids.put(path,node);
            nodes.add(new GraphNode.DocumentNode(new GraphNode.Header(node,id,location,List.of(observation.id()))));
        }
        for (var path : List.of(CHILD,UNUSED)) {
            var at=at(ROOT,path.equals(CHILD)?0:1,path.equals(CHILD)?0:10,path.equals(CHILD)?5:15);
            var observation=GraphObservation.of(id,GraphObservation.Kind.DEPENDENCY_RESOLVED,ids.get(ROOT),Optional.of(ids.get(path)),at);
            observations.add(observation);
            edges.add(GraphRelationship.of(id,GraphRelationship.Kind.DEPENDS_ON,ids.get(ROOT),ids.get(path),at,List.of(observation.id())));
        }
        return StaticGraphInputArtifact.of(new ArtifactHeader(ArtifactKind.STATIC_GRAPH_INPUT,1,List.of(origin)),CLAIM,
                new GraphPopulation(3,0,0,0,2),nodes,edges,observations);
    }
    @Test void documentDiscoveryOrderFollowsOrderedIncludes() {
        var g=dependencyOnly(List.of(ROOT,CHILD,UNUSED));
        assertEquals(List.of(ROOT,CHILD,UNUSED),g.nodes().stream().map(n -> n.location().path().orElseThrow()).toList());
        assertThrows(IllegalArgumentException.class, () -> dependencyOnly(List.of(ROOT,UNUSED,CHILD)));
    }
    @Test void topLevelOrderMustMatchOffsets() {
        var f=new Fixture(); f.include(f.root,f.child,at(ROOT,3,16,19));
        assertThrows(IllegalArgumentException.class, () -> f.build(new GraphPopulation(2,1,2,1,3)));
    }
}
