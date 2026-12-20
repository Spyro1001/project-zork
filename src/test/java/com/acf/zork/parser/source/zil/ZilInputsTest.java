package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.SourceRevision;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ZilInputsTest {
    private final SourceRevision revision = new SourceRevision("historicalsource/zork1",
            "97b7b3d68c075dd9af7da499c3e9690ada3471fd");
    private final ZilBuildOptions options = new ZilBuildOptions(Map.of());

    @Test
    void rejectsMissingProvenance() {
        assertThrows(IllegalArgumentException.class, () -> new SourceRevision(" ", "abc"));
        assertThrows(IllegalArgumentException.class, () -> new SourceRevision("repo", ""));
    }

    @Test
    void snapshotsDefinitionsInKeyOrder() {
        var input = new HashMap<>(Map.of("Z", "1", "A", "2"));
        var snapshot = new ZilBuildOptions(input);
        input.clear();
        assertEquals(List.of("A", "Z"), List.copyOf(snapshot.definitions().keySet()));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.definitions().clear());
    }

    @Test
    void requiresExplicitEncoding() {
        assertThrows(NullPointerException.class,
                () -> new ZilParseRequest(revision, "zork1.zil", null, options));
    }

    @Test
    void acceptsOnlyCanonicalRelativePaths() {
        assertEquals("src/zork1.zil", request("src/zork1.zil").entryPath());
        for (String path : List.of("", "/file", "C:/file", "a\\b", "../file",
                "a/../b", "./file", "a//b", "dir/")) {
            assertThrows(IllegalArgumentException.class, () -> request(path), path);
        }
    }

    private ZilParseRequest request(String path) {
        return new ZilParseRequest(revision, path, StandardCharsets.UTF_8, options);
    }
}
