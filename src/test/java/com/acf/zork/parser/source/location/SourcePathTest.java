package com.acf.zork.parser.source.location;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SourcePathTest {
    @Test
    void acceptsOnlyCanonicalRelativePaths() {
        assertEquals("src/zork1.zil", new SourcePath("src/zork1.zil").value());
        for (String path : java.util.List.of("", "/file", "C:/file", "a\\b", "../file",
                "a/../b", "./file", "a//b", "dir/")) {
            assertThrows(IllegalArgumentException.class, () -> new SourcePath(path), path);
        }
    }
}
