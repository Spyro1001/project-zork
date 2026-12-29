package com.acf.zork.parser.source.zil.completeness;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.verification.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageFixtures.*;
import static com.acf.zork.parser.source.zil.completeness.CoverageObligationKind.*;
import static org.junit.jupiter.api.Assertions.*;

class CoverageInventoryTest {
    @Test void populationAndUnreferencedInventoryAreDistinct() {
        assertEquals(List.of(ROOT, DEP), SCOPE.reachableDocuments());
        assertEquals(Optional.of(List.of(OTHER)), SCOPE.unreferencedDocuments());
        assertTrue(SCOPE.established());
        var partial = new CoverageScope(MANIFEST, List.of(ROOT), Optional.empty(), List.of(MISSING));
        assertFalse(partial.established());
        assertTrue(partial.unreferencedDocuments().isEmpty());
        assertEquals(List.of(MISSING), partial.unavailableRequiredDocuments());
    }
    @Test void missingEntryCanBeRepresentedWithoutFabrication() {
        var scope = new CoverageScope(MANIFEST, List.of(), Optional.empty(), List.of(ROOT));
        assertEquals(List.of(), scope.reachableDocuments());
        assertEquals(List.of(ROOT), scope.unavailableRequiredDocuments());
        assertFalse(scope.established());
    }
    @Test void rejectsInvalidPopulations() {
        for (var reachable : List.of(List.of(ROOT, ROOT), List.of(DEP, ROOT), List.of(ROOT, MISSING))) {
            assertThrows(IllegalArgumentException.class, () -> new CoverageScope(MANIFEST, reachable, Optional.empty(), List.of()));
        }
        for (var unreferenced : List.of(List.of(OTHER, OTHER), List.of(ROOT, OTHER), List.of(MISSING), List.<com.acf.zork.parser.source.location.SourcePath>of())) {
            assertThrows(IllegalArgumentException.class, () -> new CoverageScope(MANIFEST, List.of(ROOT, DEP),
                    Optional.of(unreferenced), List.of()));
        }
        assertThrows(IllegalArgumentException.class, () -> new CoverageScope(MANIFEST, List.of(ROOT), Optional.empty(), List.of(ROOT)));
        assertThrows(IllegalArgumentException.class, () -> new CoverageScope(MANIFEST, List.of(ROOT), Optional.empty(), List.of(MISSING, MISSING)));
        assertThrows(IllegalArgumentException.class, () -> new CoverageScope(MANIFEST, List.of(ROOT, DEP),
                Optional.of(List.of(OTHER)), List.of(MISSING)));
    }
    @Test void repeatedIncludeOccurrencesAndUniqueDocumentPopulation() {
        var first = id(SOURCE_DEPENDENCY, ROOT, 4, "include");
        var second = id(SOURCE_DEPENDENCY, ROOT, 12, "include");
        assertNotEquals(first, second);
        var inventory = inventory(List.of(first, second, REF), true);
        assertTrue(inventory.hasExhaustivenessEvidence());
        assertEquals(2L, inventory.exhaustiveCategories().stream()
                .filter(e -> e.kind() == SOURCE_DEPENDENCY).findFirst().orElseThrow().accountedCount());
        assertEquals(List.of(ROOT, DEP), SCOPE.reachableDocuments());
        assertThrows(IllegalArgumentException.class, () -> inventory(List.of(first, second, REF, REF), true));
    }
    @Test void emptyPopulationRequiresExplicitEvidenceForAllNineCategories() {
        var notEstablished = inventory(List.of(), false);
        var established = inventory(List.of(), true);
        assertFalse(notEstablished.hasExhaustivenessEvidence());
        assertTrue(established.hasExhaustivenessEvidence());
        assertEquals(9, established.exhaustiveCategories().size());
        assertTrue(established.exhaustiveCategories().stream().allMatch(e -> e.accountedCount() == 0));
        assertFalse(new ObligationInventory(List.of(), established.exhaustiveCategories().subList(0, 8)).hasExhaustivenessEvidence());
    }
    @ParameterizedTest @ValueSource(ints = {-1, 0, 2, 999})
    void rejectsIncorrectAccountedCount(int count) {
        assertThrows(IllegalArgumentException.class, () -> new ObligationInventory(List.of(FORM), List.of(
                new ObligationInventory.CategoryEvidence(ACTIVE_TOP_LEVEL_FORM, count,
                        evidence(prerequisite(AnalysisStage.COMPLETENESS))))));
    }
    @Test void categoryEvidenceCannotBeSourceLocalOrDuplicate() {
        assertThrows(IllegalArgumentException.class, () -> new ObligationInventory.CategoryEvidence(ACTIVE_TOP_LEVEL_FORM,
                1, evidence(FORM.location())));
        var proof = new ObligationInventory.CategoryEvidence(ACTIVE_TOP_LEVEL_FORM, 1,
                evidence(prerequisite(AnalysisStage.COMPLETENESS)));
        assertThrows(IllegalArgumentException.class, () -> new ObligationInventory(List.of(FORM), List.of(proof, proof)));
    }
    @Test void nullCollectionsAndElementsRejected() {
        assertThrows(NullPointerException.class, () -> new ObligationInventory(null, List.of()));
        assertThrows(NullPointerException.class, () -> new ObligationInventory(Arrays.asList(FORM, null), List.of()));
        assertThrows(NullPointerException.class, () -> new ObligationInventory(List.of(), null));
        assertThrows(NullPointerException.class, () -> new ObligationInventory(List.of(), Arrays.asList((ObligationInventory.CategoryEvidence) null)));
        assertThrows(NullPointerException.class, () -> new CoverageScope(MANIFEST, null, Optional.empty(), List.of()));
        assertThrows(NullPointerException.class, () -> new CoverageScope(MANIFEST, List.of(ROOT), null, List.of()));
        assertThrows(NullPointerException.class, () -> new CoverageScope(MANIFEST, List.of(ROOT), Optional.empty(), null));
    }
    @Test void scopeSnapshotReusesPreviouslyResolvedDocumentPopulation(@TempDir Path root) throws Exception {
        var contents = Map.of(ROOT, "<INSERT-FILE \"DEPENDENCY\"> <INSERT-FILE \"DEPENDENCY\">",
                DEP, "<OBJECT SENSOR>", OTHER, "<OBJECT OTHER>");
        var entries = new ArrayList<SourceFileEntry>();
        for (var entry : contents.entrySet()) {
            var bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
            var path = root.resolve(entry.getKey().value());
            Files.createDirectories(path.getParent());
            Files.write(path, bytes);
            entries.add(new SourceFileEntry(entry.getKey(), bytes.length,
                    new Sha256Digest(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)))));
        }
        var manifest = new SourceManifest(1, REQUEST, entries);
        var verified = assertInstanceOf(SourceVerificationResult.Success.class, new SourceVerifier().verify(root, manifest));
        var resolved = assertInstanceOf(IncludeResolutionResult.Success.class,
                new IncludeResolver().resolve(verified.source(), IDENTITY.tool())).source();
        assertEquals(2, resolved.occurrences().size());
        for (var path : contents.keySet()) Files.delete(root.resolve(path.value()));
        var scope = CoverageScope.fromResolved(resolved);
        assertSame(manifest, scope.manifest());
        assertEquals(List.of(ROOT, DEP), scope.reachableDocuments());
        assertEquals(Optional.of(List.of(OTHER)), scope.unreferencedDocuments());
        assertTrue(scope.established());
    }
}
