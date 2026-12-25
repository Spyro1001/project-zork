package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.IntStream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceLengthVerificationTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static IntStream truncations() {
        return IntStream.range(0, 32);
    }

    @ParameterizedTest
    @MethodSource("truncations")
    void allTruncationsDetected(int count) throws Exception {
        byte[] original = bytes("0123456789ABCDEFGHIJKLMNOPQRSTUV");
        var m = manifest(entry(ENTRY, original));
        write(temp, ENTRY, Arrays.copyOf(original, count));
        var finding = failure(verifier.verify(temp, m), SOURCE_LENGTH_MISMATCH, ENTRY);
        assertEquals("Expected 32 bytes; acquired " + count, finding.detail());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 7, 16, 31, 32, 63, 64, 255, 1024, 8191, 8192, 8193, 65536})
    void appendedBytesDetectedUsingOneByteProbe(int extra) throws Exception {
        byte[] original = bytes("abc");
        write(temp, ENTRY, Arrays.copyOf(original, original.length + extra));
        var finding = failure(verifier.verify(temp, manifest(claim(ENTRY, 3, ABC))), SOURCE_LENGTH_MISMATCH, ENTRY);
        assertEquals("Expected 3 bytes; acquired at least 4", finding.detail());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 4, 5, 16, 31, 32, 64, 1024})
    void alteredLengthClaimCannotBeMaskedByCorrectDigest(int length) throws Exception {
        write(temp, ENTRY, bytes("abc"));
        failure(verifier.verify(temp, manifest(claim(ENTRY, length, ABC))), SOURCE_LENGTH_MISMATCH, ENTRY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\n", "\r", "\r\n", " ", "\t", "雪", "😀"})
    void byteLengthIsNotDecodedCharacterCount(String suffix) throws Exception {
        String text = "abc" + suffix;
        byte[] data = bytes(text);
        write(temp, ENTRY, data);
        assertEquals(text, success(verifier.verify(temp, manifest(entry(ENTRY, data)))).entryPoint().text());
        failure(verifier.verify(temp, manifest(claim(ENTRY, 3, hash(data)))), SOURCE_LENGTH_MISMATCH, ENTRY);
    }

    @Test
    void zeroLengthClaimCannotAcceptNonemptyFileEvenWithCorrectDigest() throws Exception {
        write(temp, ENTRY, bytes("abc"));
        failure(verifier.verify(temp, manifest(claim(ENTRY, 0, ABC))), SOURCE_LENGTH_MISMATCH, ENTRY);
    }
}
