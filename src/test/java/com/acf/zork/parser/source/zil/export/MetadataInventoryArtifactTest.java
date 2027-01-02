package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.zil.completeness.*;
import com.acf.zork.parser.source.zil.review.ProcessingAccounting;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.export.ArtifactFixtures.*;
import static com.acf.zork.parser.source.zil.export.InventoryPopulation.*;
import static com.acf.zork.parser.source.zil.export.PopulationCount.*;

class MetadataInventoryArtifactTest {
    private static final ArtifactOriginId ORIGIN = origin().id();
    private static InventoryStage stage(AnalysisStage stage, InventoryStage.Status status) {
        return new InventoryStage(ORIGIN,stage,status,Optional.empty(),Optional.empty());
    }
    private static InventoryPopulation count(Kind kind,PopulationCount count) {
        return new InventoryPopulation(ORIGIN,new Key(kind),count,false,List.of());
    }
    private static MetadataInventoryArtifact report(List<InventoryStage> stages,List<InventoryPopulation> counts) {
        return MetadataInventoryArtifact.of(header(ArtifactKind.METADATA_INVENTORY),stages,counts);
    }
    private static List<Component> refs(long resolved) {
        return Arrays.stream(ReferenceFacet.values()).map(f -> new Component(f,new EstablishedCount(f==ReferenceFacet.RESOLVED?resolved:0))).toList();
    }
    @Test void countStatesAreDistinct() {
        assertNotEquals(new EstablishedCount(0),new PartialCount(0));
        assertNotEquals(new PartialCount(0),new UnavailableCount());
        assertTrue(new UnavailableCount().observed().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new EstablishedCount(-1));
        assertThrows(IllegalArgumentException.class, () -> new PartialCount(-1));
    }
    @Test void establishedPartitionConservesAllBuckets() {
        var p = new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new EstablishedCount(7),true,refs(7));
        assertEquals(4,p.components().size());
        assertEquals(p,new InventoryPopulation(ORIGIN,p.key(),p.total(),true,reversed(p.components())));
    }
    @Test void establishedPartitionRejectsMissingBucket() {
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new EstablishedCount(7),true,refs(7).subList(0,1)));
    }
    @Test void partitionRejectsWrongTotal() {
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new EstablishedCount(8),true,refs(7)));
    }
    @Test void partialCannotClaimEstablishedPartition() {
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new PartialCount(7),true,refs(7)));
    }
    @Test void incompatibleFacetRejected() {
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.MANIFEST_FILES),new EstablishedCount(7),false,refs(7)));
    }
    @Test void duplicateFacetRejected() {
        var c = refs(7).getFirst();
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new EstablishedCount(14),false,List.of(c,c)));
    }
    @Test void missingTotalCannotFabricateCount() {
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new UnavailableCount(),false,refs(0)));
    }
    @Test void countsCannotOverflow() {
        var cs = List.of(new Component(ReferenceFacet.RESOLVED,new PartialCount(Long.MAX_VALUE)),
                new Component(ReferenceFacet.UNRESOLVED,new PartialCount(1)));
        assertThrows(IllegalArgumentException.class, () -> new InventoryPopulation(ORIGIN,new Key(Kind.REFERENCES),new PartialCount(Long.MAX_VALUE),false,cs));
    }
    @Test void establishedStageReconcilesScope() {
        var stages = List.of(stage(AnalysisStage.SOURCE_IDENTITY,InventoryStage.Status.COMPLETE),stage(AnalysisStage.DEPENDENCY,InventoryStage.Status.COMPLETE));
        var counts = List.of(count(Kind.MANIFEST_FILES,new EstablishedCount(3)),count(Kind.REACHABLE_DOCUMENTS,new EstablishedCount(2)),
                count(Kind.UNREFERENCED_DOCUMENTS,new EstablishedCount(1)),count(Kind.UNAVAILABLE_REQUIRED_DOCUMENTS,new EstablishedCount(0)));
        var a = report(stages,counts); var b = report(reversed(stages),reversed(counts));
        assertEquals(a,b); assertEquals(a.hashCode(),b.hashCode());
        assertThrows(UnsupportedOperationException.class, () -> a.populations().clear());
    }
    @Test void falseManifestCountRejected() {
        assertThrows(IllegalArgumentException.class, () -> report(List.of(stage(AnalysisStage.SOURCE_IDENTITY,InventoryStage.Status.COMPLETE)),List.of(count(Kind.MANIFEST_FILES,new EstablishedCount(4)))));
    }
    @Test void establishedCountsNeedStage() {
        assertThrows(IllegalArgumentException.class, () -> report(List.of(),List.of(count(Kind.REFERENCES,new EstablishedCount(1)))));
    }
    @Test void incompleteStageCannotClaimEstablishedSemanticCount() {
        assertThrows(IllegalArgumentException.class, () -> report(List.of(stage(AnalysisStage.STATIC_SEMANTIC,InventoryStage.Status.INCOMPLETE)),List.of(count(Kind.REFERENCES,new EstablishedCount(0)))));
    }
    @Test void partialCountPreserved() {
        var a = report(List.of(stage(AnalysisStage.STATIC_SEMANTIC,InventoryStage.Status.INCOMPLETE)),List.of(count(Kind.REFERENCES,new PartialCount(0))));
        assertEquals(new PartialCount(0),a.populations().getFirst().total());
    }
    @Test void stageExhaustionCannotBeComplete() {
        assertThrows(IllegalArgumentException.class, () -> new InventoryStage(ORIGIN,AnalysisStage.STATIC_SEMANTIC,InventoryStage.Status.COMPLETE,Optional.empty(),
                Optional.of(new ProcessingAccounting(0,0,0,Optional.of(ProcessingAccounting.Limit.EVALUATION_WORK)))));
    }
    @Test void coverageCategoriesMustConserveIndependentTotal() {
        var counts = new ArrayList<InventoryPopulation>();
        counts.add(count(Kind.COVERAGE_OBLIGATIONS,new EstablishedCount(1)));
        for (var k : CoverageObligationKind.values()) counts.add(new InventoryPopulation(ORIGIN,new Key(Kind.COVERAGE_OBLIGATIONS,Optional.of(k)),
                new EstablishedCount(0),false,List.of()));
        var stages=List.of(stage(AnalysisStage.COMPLETENESS,InventoryStage.Status.COMPLETE));
        assertThrows(IllegalArgumentException.class, () -> report(stages,counts));
        counts.set(0,count(Kind.COVERAGE_OBLIGATIONS,new EstablishedCount(0)));
        assertEquals(counts.size(),report(stages,counts).populations().size());
    }
    @Test void unknownOriginRejected() {
        var s = new InventoryStage(unknown().id(),AnalysisStage.STATIC_SEMANTIC,InventoryStage.Status.UNAVAILABLE,Optional.empty(),Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> report(List.of(s),List.of()));
    }
}
