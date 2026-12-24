package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ZilInputsTest {
    private final SourceRevision revision = new SourceRevision("https://example.test/synthetic",
            new GitRevision("1".repeat(40)));
    private final ZilBuildOptions options = new ZilBuildOptions(Map.of());

    @Test
    void rejectsMissingProvenance() {
        assertThrows(IllegalArgumentException.class, () -> new SourceRevision(" ", revision.revision()));
        assertThrows(IllegalArgumentException.class, () -> new GitRevision(""));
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
                () -> new ZilParseRequest(revision, 1, "000101", new SourcePath("zork1.zil"), null, options));
    }

    @Test
    void requiresEntryPath() {
        assertThrows(NullPointerException.class,
                () -> new ZilParseRequest(revision, 1, "000101", null, StandardCharsets.UTF_8, options));
    }
}
