package com.acf.zork.parser.source.zil.export;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.acf.zork.parser.source.zil.export.ArtifactFixtures.*;

class ArtifactModelLimitsTest {
    private static MetadataInventoryArtifact empty(ArtifactModelLimits limits) {
        return MetadataInventoryArtifact.of(new ArtifactHeader(ArtifactKind.METADATA_INVENTORY,1,List.of()),List.of(),List.of(),limits);
    }
    @Test void exactBoundariesAcceptAndOneBelowRejects() {
        int length=ArtifactKind.METADATA_INVENTORY.tag().length();
        assertNotNull(empty(new ArtifactModelLimits(0,0,0,0,1,0,length,length,1)));
        assertThrows(ArtifactLimitException.class, () -> empty(new ArtifactModelLimits(0,0,0,0,0,0,length,length,1)));
        assertThrows(ArtifactLimitException.class, () -> empty(new ArtifactModelLimits(0,0,0,0,1,0,length-1,length,1)));
        assertThrows(ArtifactLimitException.class, () -> empty(new ArtifactModelLimits(0,0,0,0,1,0,length,length-1,1)));
        assertThrows(ArtifactLimitException.class, () -> empty(new ArtifactModelLimits(0,0,0,0,1,0,length,length,0)));
    }
    @Test void originLimit() {
        assertThrows(ArtifactLimitException.class, () -> MetadataInventoryArtifact.of(header(ArtifactKind.METADATA_INVENTORY),List.of(),List.of(),
                new ArtifactModelLimits(0,100,10,10,1000,1000,1000,100000,100000)));
    }
    @Test void manifestAndLinkLimits() {
        assertThrows(ArtifactLimitException.class, () -> MetadataInventoryArtifact.of(header(ArtifactKind.METADATA_INVENTORY),List.of(),List.of(),
                new ArtifactModelLimits(1,2,10,10,1000,1000,1000,100000,100000)));
        assertThrows(ArtifactLimitException.class, () -> MetadataInventoryArtifact.of(header(ArtifactKind.METADATA_INVENTORY),List.of(),List.of(),
                new ArtifactModelLimits(1,3,10,10,1000,0,1000,100000,100000)));
    }
    @Test void graphCeilings() {
        var g=new StaticGraphInputArtifactTest.Fixture().build();
        assertThrows(ArtifactLimitException.class, () -> StaticGraphInputArtifact.of(g.header(),g.eligibilityClaim(),g.population(),g.nodes(),g.relationships(),g.observations(),
                new ArtifactModelLimits(1,3,5,7,10000,10000,10000,1000000,1000000)));
        assertThrows(ArtifactLimitException.class, () -> StaticGraphInputArtifact.of(g.header(),g.eligibilityClaim(),g.population(),g.nodes(),g.relationships(),g.observations(),
                new ArtifactModelLimits(1,3,6,6,10000,10000,10000,1000000,1000000)));
    }
    @Test void hardCeilingsCannotBeRelaxed() {
        assertThrows(IllegalArgumentException.class, () -> new ArtifactModelLimits(1025,0,0,0,0,0,0,0,0));
        assertThrows(IllegalArgumentException.class, () -> new ArtifactModelLimits(0,0,0,0,0,0,0,0,-1));
    }
    @Test void failureDoesNotPoisonSubsequentBuild() {
        int len=ArtifactKind.METADATA_INVENTORY.tag().length();
        assertThrows(ArtifactLimitException.class, () -> empty(new ArtifactModelLimits(0,0,0,0,1,0,len,len,0)));
        assertEquals(empty(ArtifactModelLimits.DEFAULT),empty(new ArtifactModelLimits(0,0,0,0,1,0,len,len,1)));
    }
}
