package com.acf.zork.parser.source.zil.manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceManifestTest {
    @Test
    void minimalInventoryIncludesEntryPoint() {
        var manifest = minimal();
        assertEquals(SourceManifest.CURRENT_SCHEMA_VERSION, manifest.schemaVersion());
        assertEquals(source(), manifest.source());
        assertEquals(List.of(file(ENTRY)), manifest.files());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 2, 3, Integer.MAX_VALUE})
    void rejectsUnsupportedVersion(int version) {
        assertThrows(IllegalArgumentException.class,
                () -> new SourceManifest(version, source(), List.of(file(ENTRY))));
    }

    @Test
    void requiresSource() {
        assertThrows(NullPointerException.class, () -> new SourceManifest(1, null, List.of(file(ENTRY))));
    }

    @Test
    void requiresFileList() {
        assertThrows(NullPointerException.class, () -> manifest(null));
    }

    @Test
    void requiresAtLeastOneFile() {
        assertThrows(IllegalArgumentException.class, () -> manifest(List.of()));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void rejectsNullEntryAnywhere(int index) {
        var files = new ArrayList<>(fiveFiles());
        files.set(index, null);
        assertThrows(NullPointerException.class, () -> manifest(files));
    }

    @ParameterizedTest
    @ValueSource(strings = {"other.zil", "src/Root.zil", "SRC/root.zil", "root.zil"})
    void rejectsMissingOrCaseMismatchedEntryPoint(String path) {
        var exception = assertThrows(IllegalArgumentException.class, () -> manifest(List.of(file(path))));
        assertTrue(exception.getMessage().contains("Entry point"));
    }

    @Test
    void identicalDuplicatePathIsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> manifest(List.of(file(ENTRY), file(ENTRY))));
    }

    @Test
    void conflictingDuplicateLengthIsInvalid() {
        assertThrows(IllegalArgumentException.class,
                () -> manifest(List.of(file(ENTRY), file(ENTRY, 1, EMPTY_DIGEST))));
    }

    @Test
    void conflictingDuplicateDigestIsInvalid() {
        assertThrows(IllegalArgumentException.class,
                () -> manifest(List.of(file(ENTRY), file(ENTRY, 0, ABC_DIGEST))));
    }

    @Test
    void duplicateContentAndCaseDistinctPathsAreValid() {
        var manifest = manifest(List.of(file(ENTRY), file("src/Root.zil"), file("another.zil")));
        assertEquals(List.of("another.zil", "src/Root.zil", ENTRY),
                manifest.files().stream().map(f -> f.path().value()).toList());
        assertEquals(1, manifest.files().stream().map(SourceFileEntry::sha256).distinct().count());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 42, 119, -1, 1000, 9999})
    void sortingAndEqualityIgnoreCallerOrder(int seed) {
        var entries = new ArrayList<>(fiveFiles());
        Collections.shuffle(entries, new Random(seed));
        var manifest = manifest(entries);
        assertEquals(List.of("A/room.zil", "Z.zil", "a.zil", ENTRY, "src/é.zil"),
                manifest.files().stream().map(f -> f.path().value()).toList());
        assertEquals(manifest(fiveFiles()), manifest);
        assertEquals(manifest(fiveFiles()).hashCode(), manifest.hashCode());
    }

    @Test
    void defensiveCopyDoesNotReorderOrRetainCallerList() {
        var backing = new ArrayList<>(fiveFiles());
        var manifest = manifest(backing);
        int hash = manifest.hashCode();
        assertEquals(fiveFiles(), backing);
        backing.set(0, file("changed"));
        backing.clear();
        assertEquals(manifest(fiveFiles()), manifest);
        assertEquals(hash, manifest.hashCode());
    }

    static Stream<Consumer<List<SourceFileEntry>>> listMutations() {
        return Stream.of(l -> l.add(file("new")), l -> l.set(0, file("new")), l -> l.remove(0),
                List::clear, l -> l.addAll(List.of(file("new"))), l -> l.removeIf(f -> true),
                l -> l.replaceAll(f -> file("new")), l -> l.sort((a,b) -> 0),
                l -> { var iterator = l.iterator(); iterator.next(); iterator.remove(); },
                l -> { var iterator = l.listIterator(); iterator.next(); iterator.set(file("new")); },
                l -> l.subList(0,1).clear(), l -> l.reversed().set(0, file("new")));
    }

    @ParameterizedTest
    @MethodSource("listMutations")
    void rejectEveryExposedListMutation(Consumer<List<SourceFileEntry>> mutation) {
        var manifest = manifest(fiveFiles());
        assertThrows(UnsupportedOperationException.class, () -> mutation.accept(manifest.files()));
        assertEquals(manifest(fiveFiles()), manifest);
    }

    @ParameterizedTest
    @ValueSource(ints = {9999, 10000})
    void acceptsInventoryAtOrBelowLimit(int count) {
        var entries = new ArrayList<>(IntStream.range(1, count).mapToObj(i -> file("file-" + i)).toList());
        entries.add(file(ENTRY));
        assertEquals(count, manifest(entries).files().size());
    }

    @Test
    void rejectsInventoryAboveLimit() {
        var entries = new ArrayList<>(IntStream.range(0, SourceManifest.MAX_FILES)
                .mapToObj(i -> file("file-" + i)).toList());
        entries.add(file(ENTRY));
        assertThrows(IllegalArgumentException.class, () -> manifest(entries));
    }

    @Test
    void manifestIdentityIncludesSourceAndContents() {
        assertNotEquals(minimal(), withOptions(java.util.Map.of("A", "")));
        assertNotEquals(minimal(), manifest(List.of(file(ENTRY, 1, EMPTY_DIGEST))));
        assertNotEquals(minimal(), manifest(List.of(file(ENTRY, 0, ABC_DIGEST))));
        assertNotEquals(minimal(), manifest(List.of(file(ENTRY), file("extra"))));
    }
}
