package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceDigestVerificationTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static Stream<Arguments> vectors() {
        byte[] ascii = new byte[128];
        for (int i = 0; i < ascii.length; i++) ascii[i] = (byte) i;
        return Stream.of(
                Arguments.of(new byte[0], EMPTY),
                Arguments.of(bytes("abc"), ABC),
                Arguments.of(bytes("The quick brown fox jumps over the lazy dog"),
                        "d7a8fbb307d7809469ca9abcb0082e4f8d5651e46d3cdb762d02d0bf37c9e592"),
                Arguments.of(bytes("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
                        "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1"),
                Arguments.of(ascii, "471fb943aa23c511f6f72f8d1652d9c880cfa392ad80503120547703e56a2be5"),
                Arguments.of(bytes("\r\nline\rnext\n\t "), "bf974eaef53cf406dc3defbbffd984687bd0b2a5474b600c0a0cbef1832c2248"),
                Arguments.of(bytes("a".repeat(1_000_000)), "cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0"),
                Arguments.of(hex("00017f"), "017be35bb3c0f5a3fd14554e68c4c096c9c2593a7af8a28c5795ac363dac7117"));
    }

    @ParameterizedTest
    @MethodSource("vectors")
    void acceptsIndependentKnownAnswerVectors(byte[] data, String sha) throws Exception {
        write(temp, ENTRY, data);
        var e = claim(ENTRY, data.length, sha);
        var source = success(verifier.verify(temp, manifest(e)));
        assertEquals(new String(data, StandardCharsets.US_ASCII), source.entryPoint().text());
        assertEquals(e, source.entryPoint().entry());
    }

    @ParameterizedTest
    @MethodSource("vectors")
    void rejectsEveryKnownAnswerWithWrongDigest(byte[] data, String sha) throws Exception {
        write(temp, ENTRY, data);
        String wrong = (sha.startsWith("0") ? "1" : "0") + sha.substring(1);
        var failure = failure(verifier.verify(temp, manifest(claim(ENTRY, data.length, wrong))), SOURCE_DIGEST_MISMATCH, ENTRY);
        assertTrue(failure.detail().contains(wrong));
        assertTrue(failure.detail().contains(sha));
    }

    static IntStream eachHexDigit() {
        return IntStream.range(0, 64);
    }

    @ParameterizedTest
    @MethodSource("eachHexDigit")
    void changingAnyClaimedDigestDigitIsDetected(int index) throws Exception {
        write(temp, ENTRY, bytes("abc"));
        char[] wrong = ABC.toCharArray();
        wrong[index] = wrong[index] == '0' ? '1' : '0';
        failure(verifier.verify(temp, manifest(claim(ENTRY, 3, new String(wrong)))), SOURCE_DIGEST_MISMATCH, ENTRY);
    }

    static IntStream everyBytePosition() {
        return IntStream.range(0, 32);
    }

    @ParameterizedTest
    @MethodSource("everyBytePosition")
    void everySingleBitMutationAtEachPositionIsRejected(int position) throws Exception {
        byte[] original = bytes("0123456789ABCDEFGHIJKLMNOPQRSTUV");
        assertEquals(32, original.length);
        var m = manifest(entry(ENTRY, original));
        for (int bit = 0; bit < 8; bit++) {
            var changed = original.clone();
            changed[position] ^= (byte) (1 << bit);
            write(temp, ENTRY, changed);
            var result = verifier.verify(temp, m);
            assertEquals(SOURCE_DIGEST_MISMATCH, failures(result).getFirst().code(), "byte=" + position + " bit=" + bit);
        }
        write(temp, ENTRY, original);
        assertEquals(new String(original, StandardCharsets.UTF_8), success(verifier.verify(temp, m)).entryPoint().text());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Abc", "aBc", "abC", "ABC", "xbc", "axc", "abx", "acb", "cab", "cba",
            " bc", "a c", "ab ", "a\tc", "a\nc", "a\rc", "\000bc", "xyz", "   ", "123"})
    void rejectsSameLengthTextMutation(String changed) throws Exception {
        byte[] data = bytes(changed);
        assertEquals(3, data.length);
        write(temp, ENTRY, data);
        failure(verifier.verify(temp, manifest(claim(ENTRY, 3, ABC))), SOURCE_DIGEST_MISMATCH, ENTRY);
    }

    @Test
    void sameContentAtDifferentPathsIsValid() throws Exception {
        write(temp, "a", bytes("abc"));
        write(temp, "z", bytes("abc"));
        var source = success(verifier.verify(temp, manifest(claim("z", 3, ABC), claim("a", 3, ABC))));
        assertEquals(source.files().getFirst().entry().sha256(), source.files().getLast().entry().sha256());
        assertNotEquals(source.files().getFirst(), source.files().getLast());
    }
}
