package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourcePathResolverTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    static Stream<Arguments> mismatches() {
        return Stream.of(
                Arguments.of("Leaf.zil", "leaf.zil"),
                Arguments.of("LEAF.ZIL", "leaf.zil"),
                Arguments.of("leaf.zil", "Leaf.zil"),
                Arguments.of("dir/Leaf.zil", "dir/leaf.zil"),
                Arguments.of("DIR/leaf.zil", "dir/leaf.zil"),
                Arguments.of("dir/Sub/leaf.zil", "dir/sub/leaf.zil"),
                Arguments.of("Dir/sub/leaf.zil", "dir/sub/leaf.zil"),
                Arguments.of("dir/sub/LEAF.ZIL", "dir/sub/leaf.zil"),
                Arguments.of("Dir/Sub/Leaf.zil", "dir/sub/leaf.zil"),
                Arguments.of("dir space/Leaf", "dir space/leaf"),
                Arguments.of("É.zil", "é.zil"),
                Arguments.of("é.zil", "É.zil"),
                Arguments.of("alpha/Foo/Bar", "alpha/foo/bar"),
                Arguments.of("ALPHA/foo/bar", "alpha/foo/bar"),
                Arguments.of("a/B/c/D", "a/b/c/d"),
                Arguments.of("a/b/c/D", "a/b/c/d"),
                Arguments.of("a/b/C/d", "a/b/c/d"),
                Arguments.of("A/b/c/d", "a/b/c/d"));
    }

    @ParameterizedTest
    @MethodSource("mismatches")
    void detectsCaseAtEveryLevel(String actual, String expected) throws Exception {
        write(temp, actual, bytes("abc"));
        failure(verifier.verify(temp, manifest(claim(expected, 3, ABC))), SOURCE_PATH_CASE_MISMATCH, expected);
        assertEquals("abc", success(verifier.verify(temp, manifest(claim(actual, 3, ABC)))).entryPoint().text());
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "dir/missing", "missing/dir/leaf", "dir/sub/missing", "missing.zil",
            "dir/sub/missing/leaf", "dir/other/main.zil", "other/dir/main.zil", "dir/sub/main", "dir/sub/main.zil.bak"})
    void missingComponentIsNotInvented(String name) throws Exception {
        write(temp, "dir/sub/main.zil", bytes("abc"));
        failure(verifier.verify(temp, manifest(claim(name, 3, ABC))), SOURCE_FILE_NOT_FOUND, name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"dir", "dir/sub", "dir/sub/leaf"})
    void directoryIsNotAFile(String name) throws Exception {
        Files.createDirectories(temp.resolve(name));
        failure(verifier.verify(temp, manifest(claim(name, 0, EMPTY))), SOURCE_NOT_REGULAR_FILE, name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a/b", "a/b/c", "a/b/c/d", "a/b/c/d/e"})
    void regularFileAsParentIsRejected(String name) throws Exception {
        write(temp, "a", bytes("abc"));
        failure(verifier.verify(temp, manifest(claim(name, 3, ABC))), SOURCE_PARENT_NOT_DIRECTORY, name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"a/../z", "../z", "/z", "a//z", "a/./z", "a\\z", "C:z", "a/ ", "z/", "a/\000z"})
    void traversalAndNoncanonicalPathsRejectedByExistingModel(String name) {
        assertThrows(IllegalArgumentException.class, () -> claim(name, 0, EMPTY));
    }

    @Test
    void rejectsUnpairedSurrogatePathWithoutRepair() {
        String invalid = "file-\ud800";
        failure(verifier.verify(temp, manifest(claim(invalid, 0, EMPTY))), SOURCE_PATH_UNREPRESENTABLE, invalid);
    }

    @Test
    void caseDistinctInventoryOnCaseSensitiveFilesystem() throws Exception {
        write(temp, "A.zil", bytes("abc"));
        org.junit.jupiter.api.Assumptions.assumeFalse(Files.exists(temp.resolve("a.zil")), "Case-insensitive volume");
        write(temp, "a.zil", new byte[0]);
        var source = success(verifier.verify(temp, manifest(claim("a.zil", 0, EMPTY), claim("A.zil", 3, ABC))));
        assertEquals("abc", source.file(path("A.zil")).orElseThrow().text());
        assertEquals("", source.file(path("a.zil")).orElseThrow().text());
    }

    @Test
    void exactMatchWinsWhenMultipleCaseVariantsExist() throws Exception {
        write(temp, "a", new byte[0]);
        org.junit.jupiter.api.Assumptions.assumeFalse(Files.exists(temp.resolve("A")), "Case-insensitive volume");
        write(temp, "A", bytes("abc"));
        assertEquals("abc", success(verifier.verify(temp, manifest(claim("A", 3, ABC)))).entryPoint().text());
    }
}
