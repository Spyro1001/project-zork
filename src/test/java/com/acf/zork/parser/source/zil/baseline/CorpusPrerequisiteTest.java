package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceManifestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CorpusPrerequisiteTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\u0000"})
    void invalidExplicitRootFails(String root) {
        assertThrows(IllegalArgumentException.class, () -> CorpusPrerequisites.root(root));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "HEAD", "1234567", "ABCDEF0123456789ABCDEF0123456789ABCDEF01",
            "0000000000000000000000000000000000000000"})
    void invalidRevisionFails(String revision) {
        assertThrows(IllegalArgumentException.class, () -> CorpusPrerequisites.tool(revision));
    }

    @ParameterizedTest
    @ValueSource(ints = {40, 64})
    void fullRevisionAccepted(int length) {
        assertEquals("a".repeat(length), CorpusPrerequisites.tool("a".repeat(length)).implementationRevision().value());
    }

    @Test
    void rootMustBeExistingDirectory(@TempDir Path root) throws Exception {
        assertThrows(IllegalArgumentException.class, () -> CorpusPrerequisites.root(root.resolve("missing").toString()));
        var file = Files.createFile(root.resolve("file"));
        assertThrows(IllegalArgumentException.class, () -> CorpusPrerequisites.root(file.toString()));
        assertEquals(root.toAbsolutePath().normalize(), CorpusPrerequisites.root(root.toString()));
    }

    @Test
    void reviewedManifestLoadsOnlyMetadata() throws Exception {
        assertEquals(HistoricalBaseline.reviewedManifest(), CorpusPrerequisites.reviewedManifest());
    }

    @Test
    void changedReviewedIdentityRejectedEvenWhenJsonValid() throws Exception {
        var text = new String(HistoricalBaseline.manifestBytes(), StandardCharsets.UTF_8)
                .replace("\"release\": 119", "\"release\": 120");
        assertThrows(AssertionError.class,
                () -> HistoricalBaseline.validateReviewed(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void noncanonicalReviewedBytesRejected() throws Exception {
        var text = new String(HistoricalBaseline.manifestBytes(), StandardCharsets.UTF_8) + "\n";
        assertThrows(AssertionError.class,
                () -> HistoricalBaseline.validateReviewed(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void malformedReviewedManifestRejected() {
        assertThrows(SourceManifestException.class,
                () -> HistoricalBaseline.validateReviewed("not JSON".getBytes(StandardCharsets.UTF_8)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"delete", "length", "digest"})
    void rejectedInventoryNeverInvokesAnalyzer(String mutation, @TempDir Path root) throws Exception {
        var manifest = CorpusSyntheticFixtures.write(root, "a.zil", Map.of("a.zil", "A", "b.zil", "B"));
        Path target = root.resolve("b.zil");
        switch (mutation) {
            case "delete" -> Files.delete(target);
            case "length" -> Files.writeString(target, "BB");
            case "digest" -> Files.writeString(target, "C");
        }
        var calls = new AtomicInteger();
        assertThrows(AssertionError.class, () -> CorpusPrerequisites.characterize(root, manifest, source -> {
            calls.incrementAndGet();
            return new CorpusRunner().run(source, CorpusSyntheticFixtures.TOOL);
        }));
        assertEquals(0, calls.get());
    }

    @Test
    void changedBytesAfterAnalysisPreventCompletion(@TempDir Path root) throws Exception {
        var manifest = CorpusSyntheticFixtures.write(root, "a.zil", Map.of("a.zil", "A"));
        assertThrows(AssertionError.class, () -> CorpusPrerequisites.characterize(root, manifest, source -> {
            var report = new CorpusRunner().run(source, CorpusSyntheticFixtures.TOOL);
            try {
                Files.writeString(root.resolve("a.zil"), "B");
            } catch (java.io.IOException ex) {
                throw new java.io.UncheckedIOException(ex);
            }
            return report;
        }));
    }
}
