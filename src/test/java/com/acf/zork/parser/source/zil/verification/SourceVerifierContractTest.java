package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerifierContractTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    @Test
    void rejectsNullRootAndManifest() {
        assertThrows(NullPointerException.class, () -> verifier.verify(null, manifest(claim(ENTRY, 0, EMPTY))));
        assertThrows(NullPointerException.class, () -> verifier.verify(temp, null));
        assertThrows(NullPointerException.class, () -> verifier.verify(null, null));
    }

    @Test
    void missingRootIsOneInventoryFailure() {
        failure(verifier.verify(temp.resolve("absent"), manifest(claim(ENTRY, 0, EMPTY))),
                SOURCE_ROOT_NOT_FOUND, null);
    }

    @Test
    void fileIsNotRoot() throws Exception {
        Path root = Files.createFile(temp.resolve("file"));
        failure(verifier.verify(root, manifest(claim(ENTRY, 0, EMPTY))), SOURCE_ROOT_NOT_DIRECTORY, null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"root.zil", "src/main.zil", "folder/sub/leaf", "UPPER", "two words.zil",
            "archive.txt", ".hidden", "folder/a.b", "folder/noextension", "é.zil", "雪.zil", "emoji-😀.zil"})
    void acceptsExactExistingFileWithoutExtensionRestriction(String name) throws Exception {
        write(temp, name, bytes("abc"));
        var source = success(verifier.verify(temp, manifest(claim(name, 3, ABC))));
        assertEquals("abc", source.entryPoint().text());
        assertEquals(path(name), source.entryPoint().path());
    }

    @Test
    void emptySourceIsValid() throws Exception {
        write(temp, ENTRY, new byte[0]);
        var source = success(verifier.verify(temp, manifest(claim(ENTRY, 0, EMPTY))));
        assertEquals("", source.entryPoint().text());
    }

    @Test
    void normalizedRootIsAccepted() throws Exception {
        write(temp, ENTRY, bytes("abc"));
        Files.createDirectory(temp.resolve("child"));
        var manifest = manifest(claim(ENTRY, 3, ABC));
        assertEquals(verifier.verify(temp, manifest), verifier.verify(temp.resolve("child/.."), manifest));
    }

    @Test
    void relativeRootIsAccepted() throws Exception {
        // Relativize within the same filesystem/volume; use a real relative path.
        Path cwd = Path.of("").toAbsolutePath();
        org.junit.jupiter.api.Assumptions.assumeTrue(cwd.getRoot().equals(temp.getRoot()));
        write(temp, ENTRY, bytes("abc"));
        var manifest = manifest(claim(ENTRY, 3, ABC));
        assertEquals(verifier.verify(temp, manifest), verifier.verify(cwd.relativize(temp), manifest));
    }

    @Test
    void exactPathLookupAndEntryPointDoNotUseFilesystemRules() throws Exception {
        write(temp, "src/A.zil", bytes("abc"));
        write(temp, "src/Z.zil", new byte[0]);
        var m = manifest(claim("src/Z.zil", 0, EMPTY), claim("src/A.zil", 3, ABC));
        var source = success(verifier.verify(temp, m));
        assertSame(m, source.manifest());
        assertSame(source.files().getLast(), source.entryPoint());
        assertSame(source.files().getFirst(), source.file(path("src/A.zil")).orElseThrow());
        assertTrue(source.file(path("src/a.zil")).isEmpty());
        assertTrue(source.file(path("missing")).isEmpty());
        assertThrows(NullPointerException.class, () -> source.file(null));
    }
}
