package com.acf.zork.parser.source;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class GitRevisionTest {
    static Stream<String> validRevisions() {
        return Stream.of("a".repeat(40), "f".repeat(40), "0".repeat(39) + "1",
                "0123456789abcdef".repeat(2) + "01234567",
                "b".repeat(64), "f".repeat(64), "0".repeat(63) + "1",
                "0123456789abcdef".repeat(4));
    }

    @ParameterizedTest
    @MethodSource("validRevisions")
    void preservesFullRevisionAndValueSemantics(String value) {
        var first = new GitRevision(value);
        var second = new GitRevision(new String(value));
        assertEquals(value, first.value());
        assertEquals(first, second);
        assertEquals(second, first);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 7, 12, 39, 41, 63, 65, 128})
    void rejectsOtherLengths(int length) {
        assertThrows(IllegalArgumentException.class, () -> new GitRevision("a".repeat(length)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"G", "A", "z", "-", "_", " ", "\t", "\r", "\n", "\u0000", "é", "０"})
    void rejectsNonCanonicalCharactersAtEitherBoundary(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new GitRevision(invalid + "a".repeat(39)));
        assertThrows(IllegalArgumentException.class, () -> new GitRevision("b".repeat(63) + invalid));
    }

    @ParameterizedTest
    @ValueSource(strings = {"HEAD", "main", "refs/heads/main", "v1.0.0", "HEAD~1", "UNKNOWN", "DIRTY"})
    void rejectsSymbolicRevisions(String ref) {
        assertThrows(IllegalArgumentException.class, () -> new GitRevision(ref));
    }

    @ParameterizedTest
    @ValueSource(ints = {40, 64})
    void rejectsNullObjectId(int length) {
        assertThrows(IllegalArgumentException.class, () -> new GitRevision("0".repeat(length)));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> new GitRevision(null));
    }

    @Test
    void distinguishesRevisionsAndHashFormats() {
        var baseline = new GitRevision("a".repeat(40));
        assertNotEquals(baseline, new GitRevision("b".repeat(40)));
        assertNotEquals(baseline, new GitRevision("a".repeat(64)));
        assertNotEquals(baseline, baseline.value());
    }
}
