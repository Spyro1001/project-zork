package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class HistoricalBaselineTest {
    @Test
    void committedManifestMatchesReviewedEvidenceAndGoldenBytes() throws Exception {
        var manifest = HistoricalBaseline.loadReviewed();
        assertEquals(10, manifest.files().size());
        assertEquals(345_199L, manifest.files().stream().mapToLong(SourceFileEntry::byteLength).sum());
    }

    @Test
    void independentlyConstructedManifestWritesExactlyTheGoldenBytes() throws Exception {
        assertArrayEquals(HistoricalBaseline.manifestBytes(),
                new SourceManifestCodec().write(HistoricalBaseline.reviewedManifest()));
    }

    @Test
    void independentlyLoadedManifestIsDeterministicAndImmutable() throws Exception {
        var first = HistoricalBaseline.loadReviewed();
        var second = HistoricalBaseline.loadReviewed();
        assertNotSame(first, second);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertThrows(UnsupportedOperationException.class, () -> first.files().clear());
        assertThrows(UnsupportedOperationException.class,
                () -> first.source().buildOptions().definitions().put("unexpected", "option"));
    }

    @Test
    void manifestPathsAreExactAndCanonical() throws Exception {
        assertEquals(List.of("1actions.zil", "1dungeon.zil", "gclock.zil", "gglobals.zil",
                        "gmacros.zil", "gmain.zil", "gparser.zil", "gsyntax.zil", "gverbs.zil", "zork1.zil"),
                HistoricalBaseline.loadReviewed().files().stream().map(e -> e.path().value()).toList());
    }

    static Stream<SourceFileEntry> reviewedEntries() {
        return HistoricalBaseline.reviewedManifest().files().stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("reviewedEntries")
    void eachEntryMatchesIndependentEvidence(SourceFileEntry expected) throws Exception {
        var manifest = HistoricalBaseline.loadReviewed();
        var actual = manifest.files().stream().filter(e -> e.path().equals(expected.path())).findFirst();
        assertEquals(expected, actual.orElseThrow());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void explicitlyRequestedVerificationRequiresARoot(String property) {
        assertThrows(IllegalArgumentException.class, () -> HistoricalBaseline.requireRoot(property));
    }

    @Test
    void rootMustExistAndBeADirectory(@TempDir Path temp) throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> HistoricalBaseline.requireRoot(temp.resolve("missing").toString()));
        Path regularFile = Files.createFile(temp.resolve("not-directory"));
        assertThrows(IllegalArgumentException.class, () -> HistoricalBaseline.requireRoot(regularFile.toString()));
        assertEquals(temp.toAbsolutePath().normalize(), HistoricalBaseline.requireRoot(temp.toString()));
    }
}
