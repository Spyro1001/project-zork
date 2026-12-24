package com.acf.zork.parser.source.zil.manifest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class Sha256DigestTest {
    static Stream<String> validDigests() {
        return Stream.of(EMPTY_DIGEST, ABC_DIGEST, "0".repeat(64), "f".repeat(64),
                "0".repeat(63) + "1", "a".repeat(64), "0123456789abcdef".repeat(4));
    }

    @ParameterizedTest
    @MethodSource("validDigests")
    void retainsCanonicalTextAndValueSemantics(String text) {
        var digest = new Sha256Digest(text);
        var copy = new Sha256Digest(new String(text));
        assertEquals(text, digest.value());
        assertEquals(digest, copy);
        assertEquals(copy, digest);
        assertEquals(copy.hashCode(), digest.hashCode());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 7, 32, 40, 63, 65, 66, 128, 1024})
    void rejectsIncorrectLengths(int length) {
        assertThrows(IllegalArgumentException.class, () -> new Sha256Digest("a".repeat(length)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "F", "G", "g", "z", " ", "\t", "\n", "\r", "\u0000", "é", "０", "١", "-", "_", "+", "/"})
    void rejectsNonCanonicalCharactersAtEitherEnd(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new Sha256Digest(invalid + "1".repeat(63)));
        assertThrows(IllegalArgumentException.class, () -> new Sha256Digest("1".repeat(63) + invalid));
    }

    static IntStream positions() {
        return IntStream.range(0, 64);
    }

    @ParameterizedTest
    @MethodSource("positions")
    void rejectsEverySinglePositionMutationToInvalidUppercaseOrNonHex(int index) {
        String base = "a".repeat(64);
        for (char invalid : new char[]{'A', 'g', ' '}) {
            String altered = base.substring(0, index) + invalid + base.substring(index + 1);
            assertThrows(IllegalArgumentException.class, () -> new Sha256Digest(altered));
        }
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> new Sha256Digest(null));
    }

    @Test
    void distinguishesDigestsAndTypes() {
        assertNotEquals(new Sha256Digest(EMPTY_DIGEST), new Sha256Digest(ABC_DIGEST));
        assertNotEquals(new Sha256Digest(EMPTY_DIGEST), EMPTY_DIGEST);
        assertNotEquals(new Sha256Digest(EMPTY_DIGEST), null);
    }

    @Test
    void rejectsPrefixedOrPaddedDigests() {
        for (String value : new String[]{"0x" + ABC_DIGEST, ABC_DIGEST + " ", " " + ABC_DIGEST,
                ABC_DIGEST.toUpperCase(java.util.Locale.ROOT)}) {
            assertThrows(IllegalArgumentException.class, () -> new Sha256Digest(value));
        }
    }
}
