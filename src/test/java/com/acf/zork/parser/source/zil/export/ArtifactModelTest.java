package com.acf.zork.parser.source.zil.export;

import com.acf.zork.parser.source.location.*;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.export.ArtifactFixtures.*;

class ArtifactModelTest {
    @Test void artifactKindsAreClosed() {
        assertEquals(3,Artifact.class.getPermittedSubclasses().length);
        assertEquals(3,ArtifactKind.values().length);
        assertThrows(IllegalArgumentException.class, () -> new ArtifactHeader(ArtifactKind.METADATA_INVENTORY,2,List.of()));
        assertThrows(IllegalArgumentException.class, () -> DiagnosticsReportArtifact.of(header(ArtifactKind.METADATA_INVENTORY),List.of(),List.of(),List.of(),List.of()));
    }
    @Test void headersAreImmutableAndCanonical() {
        var origins = new ArrayList<>(List.of(origin(),unknown()));
        var header = new ArtifactHeader(ArtifactKind.METADATA_INVENTORY,1,origins);
        var other = new ArtifactHeader(ArtifactKind.METADATA_INVENTORY,1,reversed(origins));
        origins.clear();
        assertEquals(header,other); assertEquals(header.hashCode(),other.hashCode());
        assertEquals(2,header.origins().size());
        assertThrows(UnsupportedOperationException.class, () -> header.origins().clear());
    }
    @Test void duplicateOriginsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ArtifactHeader(ArtifactKind.DIAGNOSTICS_REPORT,1,List.of(origin(),origin())));
    }
    @Test void unavailableOriginsStayUnavailable() {
        assertFalse(unknown().fullyIdentified());
        assertTrue(origin().fullyIdentified());
        assertNotEquals(unknown().id(),origin().id());
    }
    @Test void originIdIsCheckedNotTrusted() {
        var o = origin();
        assertThrows(IllegalArgumentException.class, () -> new ArtifactOrigin(unknown().id(),o.source(),o.importer(),o.coverageProfile(),o.manifestSha256(),o.evidenceSha256(),o.scope()));
    }
    @Test void identityNamespacesCannotBeSubstituted() {
        String id = origin().id().value();
        assertThrows(IllegalArgumentException.class, () -> new GraphNodeId(id));
        assertThrows(IllegalArgumentException.class, () -> new ArtifactDiagnosticId(id));
        assertThrows(IllegalArgumentException.class, () -> new GraphRelationshipId(id));
        assertThrows(IllegalArgumentException.class, () -> new GraphObservationId(id));
    }
    @Test void fingerprintsIgnoreMapOrderButNotExactStrings() {
        var first = new LinkedHashMap<String,String>(); first.put("B","two"); first.put("A","one");
        var second = new LinkedHashMap<String,String>(); second.put("A","one"); second.put("B","two");
        assertEquals(ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(first)),ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(second)));
        var x = new ZilBuildOptions(Map.of("AB","C"));
        var y = new ZilBuildOptions(Map.of("A","BC"));
        assertNotEquals(ArtifactSourceIdentity.fingerprint(x),ArtifactSourceIdentity.fingerprint(y));
        assertNotEquals(ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(Map.of("A",""))),ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(Map.of())));
        assertNotEquals(ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(Map.of("A",String.valueOf((char)0xd800)))),
                ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(Map.of("A","?"))));
    }
    @Test void independentlyFramedFingerprintVector() {
        assertEquals("5aaed04679cbcae855a9c5b63305ddc60ef1350c41c9dbfbf9fc3cf4f13ea42e",ArtifactSourceIdentity.fingerprint(new ZilBuildOptions(Map.of("A","one","B","two"))).value());
    }
    @Test void scopeCanonicalizesOnlyUnorderedLists() {
        assertEquals(scope(),new ArtifactScope(1,SOURCE,reversed(FILES),List.of(ROOT,CHILD),Optional.of(List.of(UNUSED)),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ArtifactScope(1,SOURCE,FILES,List.of(CHILD,ROOT),Optional.of(List.of(UNUSED)),List.of()));
    }
    @Test void invalidScopePartitionRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ArtifactScope(1,SOURCE,FILES,List.of(ROOT,CHILD),Optional.of(List.of()),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ArtifactScope(1,SOURCE,FILES,List.of(ROOT,CHILD),Optional.of(List.of(CHILD,UNUSED)),List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ArtifactScope(1,SOURCE,FILES,List.of(ROOT,CHILD),Optional.empty(),List.of(CHILD)));
    }
    @Test void scopeDefensivelySnapshotsNestedLists() {
        var files = new ArrayList<>(FILES); var reachable = new ArrayList<>(List.of(ROOT,CHILD)); var unused = new ArrayList<>(List.of(UNUSED));
        var s = new ArtifactScope(1,SOURCE,files,reachable,Optional.of(unused),List.of());
        files.clear(); reachable.clear(); unused.clear();
        assertEquals(scope(),s);
        assertThrows(UnsupportedOperationException.class, () -> s.unreferencedDocuments().orElseThrow().clear());
    }
    @Test void incompleteScopeNotFullyIdentified() {
        var s = new ArtifactScope(1,SOURCE,FILES,List.of(ROOT),Optional.empty(),List.of(CHILD));
        assertFalse(origin(s).fullyIdentified());
        assertNotEquals(origin().id(),origin(s).id());
    }
    @Test void locationVariantsDoNotInventCoordinates() {
        assertEquals(Optional.of(ROOT),new ArtifactLocation.DocumentLocation(ROOT).path());
        assertTrue(unavailable(ArtifactLocation.UnavailableReason.NO_ORIGINAL_LOCATION).path().isEmpty());
        assertEquals(OptionalInt.of(0),at(ROOT,0,1,3).expressionIndex());
        assertThrows(IllegalArgumentException.class, () -> new ArtifactLocation.SpanLocation(at(ROOT,0,1,3).span(),OptionalInt.of(-1)));
    }
    @Test void identityCanBeComputedConcurrently() throws Exception {
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Callable<ArtifactOriginId>>();
            for (int i=0;i<24;i++) tasks.add(() -> origin().id());
            for (var future : executor.invokeAll(tasks)) assertEquals(origin().id(),future.get());
        }
    }
}
