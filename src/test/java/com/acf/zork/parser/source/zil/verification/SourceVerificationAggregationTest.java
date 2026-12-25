package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerificationAggregationTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 42L, 119L, 1000L, 880429L, -1L})
    void mixedFailuresReportedExactlyOnceInCanonicalPathOrder(long seed) throws Exception {
        var valid = claim("Z-valid", 3, ABC);
        byte[] invalid = hex("c0af");
        byte[] bom = hex("efbbbf");
        var entries = new ArrayList<>(List.of(valid,
                claim("A-missing", 0, EMPTY),
                claim("b-length", 3, ABC),
                claim("c-digest", 3, ABC),
                entry("d-decoding", invalid),
                entry("e-bom", bom),
                claim("f-directory", 0, EMPTY),
                claim("g-case", 0, EMPTY),
                claim("h-oversized", Long.MAX_VALUE, EMPTY),
                claim("i-valid", 0, EMPTY)));
        write(temp, "Z-valid", bytes("abc"));
        write(temp, "b-length", bytes("x"));
        write(temp, "c-digest", bytes("xyz"));
        write(temp, "d-decoding", invalid);
        write(temp, "e-bom", bom);
        Files.createDirectory(temp.resolve("f-directory"));
        write(temp, "G-case", new byte[0]);
        write(temp, "i-valid", new byte[0]);
        var expectedPaths = List.of("A-missing", "b-length", "c-digest", "d-decoding", "e-bom",
                "f-directory", "g-case", "h-oversized");
        var expectedCodes = List.of(SOURCE_FILE_NOT_FOUND, SOURCE_LENGTH_MISMATCH, SOURCE_DIGEST_MISMATCH,
                SOURCE_DECODING_FAILURE, SOURCE_UNEXPECTED_BOM, SOURCE_NOT_REGULAR_FILE,
                SOURCE_PATH_CASE_MISMATCH, SOURCE_FILE_SIZE_LIMIT);
        var reference = verifier.verify(temp, manifest(entries.toArray(SourceFileEntry[]::new)));
        for (int i = 0; i < 5; i++) {
            Collections.shuffle(entries, new Random(seed + i));
            var m = manifest(java.nio.charset.StandardCharsets.UTF_8, valid.path().value(), entries.toArray(SourceFileEntry[]::new));
            var result = verifier.verify(temp, m);
            assertEquals(reference, result);
            assertEquals(expectedPaths, failures(result).stream().map(f -> f.path().orElseThrow().value()).toList());
            assertEquals(expectedCodes, failures(result).stream().map(SourceVerificationFailure::code).toList());
            assertFalse(result.toString().contains(temp.toString()));
        }
    }

    @Test
    void failureBeforeAndAfterValidEntriesDoesNotPublishPartialText() throws Exception {
        write(temp, "b", bytes("abc"));
        write(temp, "c", bytes("abc"));
        var failed = manifest(claim("b", 3, ABC), claim("a", 0, EMPTY), claim("c", 3, ABC), claim("z", 0, EMPTY));
        var result = verifier.verify(temp, failed);
        assertInstanceOf(SourceVerificationResult.Failure.class, result);
        assertEquals(List.of(path("a"), path("z")),
                failures(result).stream().map(f -> f.path().orElseThrow()).toList());
        assertFalse(result.toString().contains("abc"));
        write(temp, "a", new byte[0]);
        write(temp, "z", new byte[0]);
        assertEquals(4, success(verifier.verify(temp, failed)).files().size());
    }

    @Test
    void pathPrecedesLengthAndLengthPrecedesDigestAndDecoding() throws Exception {
        var manifest = manifest(claim(ENTRY, 1, "0".repeat(64)));
        failure(verifier.verify(temp, manifest), SOURCE_FILE_NOT_FOUND, ENTRY);
        write(temp, ENTRY, hex("c0af"));
        failure(verifier.verify(temp, manifest), SOURCE_LENGTH_MISMATCH, ENTRY);
        failure(verifier.verify(temp, manifest(claim(ENTRY, 2, "0".repeat(64)))), SOURCE_DIGEST_MISMATCH, ENTRY);
        failure(verifier.verify(temp, manifest(entry(ENTRY, hex("c0af")))), SOURCE_DECODING_FAILURE, ENTRY);
    }
}
