package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.baseline.HistoricalSourceChecks.*;

/** Explicit opt-in only: none of these checks may be skipped for an unavailable checkout. */
class HistoricalSourceIT {
    private static Path root;
    private static SourceManifest manifest;
    private static VerifiedSource original;

    @BeforeAll
    static void verifyPrerequisites() throws Exception {
        root = HistoricalBaseline.requireRoot(System.getProperty(HistoricalBaseline.ROOT_PROPERTY));
        manifest = HistoricalBaseline.loadReviewed();
        original = accept(root, manifest);
    }

    @AfterAll
    static void originalSourceRemainsUnchanged() throws Exception {
        if (original != null) {
            checkOriginal(root, manifest, original);
        }
    }

    static Stream<SourceFileEntry> entries() {
        return HistoricalBaseline.reviewedManifest().files().stream();
    }

    static Stream<Arguments> mutations() {
        return entries().flatMap(entry -> Arrays.stream(Mutation.values()).map(m -> Arguments.of(entry, m)));
    }

    static Stream<Arguments> claims() {
        return entries().flatMap(entry -> Stream.of(Arguments.of(entry, true), Arguments.of(entry, false)));
    }

    @Test
    void completeExternalInventoryAccepts() {
        HistoricalBaseline.require(original.equals(accept(root, manifest)), "Complete baseline differs");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entries")
    void everyFileMatchesRawEvidenceAndPreservesBytes(SourceFileEntry entry) throws Exception {
        checkFile(root, original, entry);
    }

    @Test
    void independentLoadsAndRelocationAreEquivalent(@TempDir Path destination) throws Exception {
        repeatAndRelocate(root, destination, manifest, original);
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("mutations")
    void eachMutationRejectsAndRestorationAccepts(SourceFileEntry entry, Mutation mutation,
                                                  @TempDir Path destination) throws Exception {
        mutateAndRestore(root, destination, manifest, original, entry, mutation);
    }

    @ParameterizedTest(name = "{0} / length claim changed = {1}")
    @MethodSource("claims")
    void eachAlteredManifestClaimRejects(SourceFileEntry entry, boolean changeLength) {
        rejectAlteredClaim(root, manifest, entry, changeLength);
    }
}
