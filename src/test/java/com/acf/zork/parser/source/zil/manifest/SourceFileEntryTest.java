package com.acf.zork.parser.source.zil.manifest;

import com.acf.zork.parser.source.location.SourcePath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.manifest.ManifestFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceFileEntryTest {
    @ParameterizedTest
    @ValueSource(strings = {"a.zil", "src/main.zil", "src/world/room.zil", "ROOM.ZIL", "not-an-extension",
            "file with spaces", ".hidden", "src/é.zil", "雪.zil", "foo..bar", " leading", "trailing "})
    void preservesExistingCanonicalPathContract(String value) {
        var path = new SourcePath(value);
        var digest = new Sha256Digest(EMPTY_DIGEST);
        var entry = new SourceFileEntry(path, 0, digest);
        assertSame(path, entry.path());
        assertSame(digest, entry.sha256());
        assertEquals(value, entry.path().value());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "/", "/rooms.zil", "C:/rooms.zil", "C:\\rooms.zil",
            "../rooms.zil", "src/../rooms.zil", "./rooms.zil", "src/./rooms.zil", "src//rooms.zil",
            "src/", "src\\rooms.zil", "a\u0000b", "src/ /rooms.zil", "//server/share", "\\\\server\\share",
            ".", "..", "a:b"})
    void existingPathTypeRejectsNonCanonicalSpelling(String value) {
        assertThrows(IllegalArgumentException.class, () -> file(value));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 3, Integer.MAX_VALUE, 2147483648L, Long.MAX_VALUE})
    void retainsNonnegativeLongLength(long length) {
        assertEquals(length, file(ENTRY, length, ABC_DIGEST).byteLength());
    }

    @ParameterizedTest
    @ValueSource(longs = {-1, -2, Integer.MIN_VALUE, Long.MIN_VALUE})
    void rejectsNegativeLength(long length) {
        assertThrows(IllegalArgumentException.class, () -> file(ENTRY, length, ABC_DIGEST));
    }

    @Test
    void requiresPath() {
        assertThrows(NullPointerException.class, () -> new SourceFileEntry(null, 1, new Sha256Digest(ABC_DIGEST)));
    }

    @Test
    void requiresDigest() {
        assertThrows(NullPointerException.class, () -> new SourceFileEntry(new SourcePath(ENTRY), 0, null));
    }

    @Test
    void independentEqualEntriesHaveEqualHashes() {
        var a = file(ENTRY);
        var b = file(new String(ENTRY), 0, new String(EMPTY_DIGEST));
        assertEquals(a, b);
        assertEquals(b, a);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void everyComponentContributesToIdentity() {
        var a = file(ENTRY);
        assertNotEquals(a, file("src/Root.zil"));
        assertNotEquals(a, file(ENTRY, 1, EMPTY_DIGEST));
        assertNotEquals(a, file(ENTRY, 0, ABC_DIGEST));
    }
}
