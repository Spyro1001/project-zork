package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.RandomAccessFile;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerificationResourceLimitTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    @ParameterizedTest
    @ValueSource(longs = {16_777_217L, 16_777_218L, 33_554_432L, 134_217_728L,
            134_217_729L, Integer.MAX_VALUE, (long) Integer.MAX_VALUE + 1, Long.MAX_VALUE - 1, Long.MAX_VALUE})
    void oversizedClaimsRejectedBeforeAnyFileAccessOrConversion(long length) {
        // If the verifier attempted path resolution first, this would report a missing file.
        failure(verifier.verify(temp, manifest(claim(ENTRY, length, EMPTY))), SOURCE_FILE_SIZE_LIMIT, ENTRY);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 8191, 8192, 8193, 65_536, 1_048_576, 16_777_215, 16_777_216})
    @Timeout(20)
    void rawFilesAtOrBelowPerFileCeilingCanBeVerified(int size) throws Exception {
        byte[] data = new byte[size];
        Arrays.fill(data, (byte) 'a');
        write(temp, ENTRY, data);
        var source = success(verifier.verify(temp, manifest(entry(ENTRY, data))));
        assertEquals(size, source.entryPoint().text().length());
        if (size > 0) {
            assertEquals('a', source.entryPoint().text().charAt(size - 1));
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {16_777_217L, 128L * 1024 * 1024, 256L * 1024 * 1024})
    @Timeout(10)
    void sparseOversizedActualFileIsNotReadInFull(long actual) throws Exception {
        Path path = write(temp, ENTRY, bytes("abc"));
        try (var file = new RandomAccessFile(path.toFile(), "rw")) {
            file.setLength(actual);
        }
        var finding = failure(verifier.verify(temp, manifest(claim(ENTRY, 3, ABC))), SOURCE_LENGTH_MISMATCH, ENTRY);
        assertEquals("Expected 3 bytes; acquired at least 4", finding.detail());
    }

    @ParameterizedTest
    @ValueSource(ints = {7, 8, 9, 10, 11})
    void aggregateCeilingPreflight(int count) {
        var entries = new ArrayList<SourceFileEntry>();
        for (int i = 0; i < count; i++) {
            entries.add(claim("file-" + i, SourceVerifier.MAX_FILE_BYTES, EMPTY));
        }
        var m = manifest(entries.toArray(SourceFileEntry[]::new));
        var result = verifier.verify(temp, m);
        if (count <= 8) {
            assertEquals(count, failures(result).size());
            assertTrue(failures(result).stream().allMatch(f -> f.code() == SOURCE_FILE_NOT_FOUND));
        } else {
            failure(result, SOURCE_INVENTORY_SIZE_LIMIT, null);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 1024, 16_777_216})
    void aggregateExactBoundaryPlusOne(int excess) {
        var entries = new ArrayList<SourceFileEntry>();
        for (int i = 0; i < 8; i++) {
            entries.add(claim("file-" + i, SourceVerifier.MAX_FILE_BYTES, EMPTY));
        }
        entries.add(claim("zero-or-extra", excess, EMPTY));
        var result = verifier.verify(temp, manifest(entries.toArray(SourceFileEntry[]::new)));
        if (excess == 0) {
            assertEquals(9, failures(result).size());
            assertTrue(failures(result).stream().allMatch(f -> f.code() == SOURCE_FILE_NOT_FOUND));
        } else {
            failure(result, SOURCE_INVENTORY_SIZE_LIMIT, null);
        }
    }

    @Test
    void multipleLongMaxClaimsDoNotOverflowAndDoNotMaskOtherIndependentFailures() throws Exception {
        write(temp, "b", bytes("abc"));
        var m = manifest(claim("a", Long.MAX_VALUE, EMPTY), claim("z", Long.MAX_VALUE, EMPTY), claim("b", 3, ABC),
                claim("bad", 1, EMPTY));
        var failures = failures(verifier.verify(temp, m));
        assertEquals(java.util.List.of(SOURCE_FILE_SIZE_LIMIT, SOURCE_FILE_NOT_FOUND, SOURCE_FILE_SIZE_LIMIT),
                failures.stream().map(SourceVerificationFailure::code).toList());
        assertEquals(java.util.List.of("a", "bad", "z"), failures.stream().map(f -> f.path().orElseThrow().value()).toList());
    }
}
