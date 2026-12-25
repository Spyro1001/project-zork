package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.concurrent.TimeUnit;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

class SourceFilesystemSafetyTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    private Path link(Path path, Path destination) throws IOException {
        try {
            return Files.createSymbolicLink(path, destination);
        } catch (UnsupportedOperationException | IOException | SecurityException exception) {
            assumeTrue(false, "Symbolic links unavailable: " + exception.getClass().getSimpleName());
            throw new AssertionError("Unreachable", exception);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void externalAndInternalFileLinksRejectedEvenWithMatchingBytes(boolean inside) throws Exception {
        Path root = Files.createDirectory(temp.resolve("src"));
        Path target = write(inside ? root : temp, "target", bytes("abc"));
        link(root.resolve("alias"), target);
        failure(verifier.verify(root, manifest(claim("alias", 3, ABC))), SOURCE_SYMBOLIC_LINK, "alias");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void externalAndInternalDirectoryLinksRejected(boolean inside) throws Exception {
        Path root = Files.createDirectory(temp.resolve("src"));
        Path target = Files.createDirectory((inside ? root : temp).resolve("target"));
        write(target, "leaf", bytes("abc"));
        link(root.resolve("alias"), target);
        failure(verifier.verify(root, manifest(claim("alias/leaf", 3, ABC))), SOURCE_SYMBOLIC_LINK, "alias/leaf");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "a/b", "a/b/c"})
    void linksAtAnyIntermediateDepthAreRejected(String name) throws Exception {
        Path root = Files.createDirectory(temp.resolve("root"));
        Path outside = Files.createDirectory(temp.resolve("outside"));
        write(outside, "leaf", bytes("abc"));
        Path alias = root.resolve(name);
        Files.createDirectories(alias.getParent());
        link(alias, outside);
        failure(verifier.verify(root, manifest(claim(name + "/leaf", 3, ABC))), SOURCE_SYMBOLIC_LINK, name + "/leaf");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rootLinkIsRejected(boolean broken) throws Exception {
        Path target = temp.resolve("target");
        if (!broken) {
            Files.createDirectory(target);
            write(target, "a", bytes("abc"));
        }
        Path alias = link(temp.resolve("alias"), target);
        failure(verifier.verify(alias, manifest(claim("a", 3, ABC))), SOURCE_ROOT_SYMBOLIC_LINK, null);
    }

    @Test
    void brokenLinkIsNotMisclassifiedAsMissing() throws Exception {
        link(temp.resolve("broken"), temp.resolve("not-there"));
        failure(verifier.verify(temp, manifest(claim("broken", 0, EMPTY))), SOURCE_SYMBOLIC_LINK, "broken");
    }

    @Test
    @Timeout(10)
    void cyclicLinksAreRejectedWithoutFollowingThem() throws Exception {
        Path a = temp.resolve("a");
        Path b = temp.resolve("b");
        link(a, b);
        link(b, a);
        failure(verifier.verify(temp, manifest(claim("a", 0, EMPTY))), SOURCE_SYMBOLIC_LINK, "a");
        failure(verifier.verify(temp, manifest(claim("b/leaf", 0, EMPTY))), SOURCE_SYMBOLIC_LINK, "b/leaf");
        failure(verifier.verify(a, manifest(claim("leaf", 0, EMPTY))), SOURCE_ROOT_SYMBOLIC_LINK, null);
    }

    @Test
    void unrelatedLinkIsNeverOpened() throws Exception {
        write(temp, "main", bytes("abc"));
        link(temp.resolve("unrelated"), temp.resolve("unrelated"));
        assertEquals("abc", success(verifier.verify(temp, manifest(claim("main", 3, ABC)))).entryPoint().text());
    }

    @Test
    void relativeLinkIsRejected() throws Exception {
        write(temp, "target", bytes("abc"));
        link(temp.resolve("alias"), Path.of("target"));
        failure(verifier.verify(temp, manifest(claim("alias", 3, ABC))), SOURCE_SYMBOLIC_LINK, "alias");
    }

    @Test
    void callerEnclosingDirectoryMayBeAnAlias() throws Exception {
        Path parent = Files.createDirectory(temp.resolve("real"));
        Path root = Files.createDirectory(parent.resolve("root"));
        write(root, "a", bytes("abc"));
        Path enclosing = link(temp.resolve("alias"), parent);
        var m = manifest(claim("a", 3, ABC));
        assertEquals(verifier.verify(root, m), verifier.verify(enclosing.resolve("root"), m));
    }

    @Test
    void unreadableFileWhenPermissionEnforced() throws Exception {
        assumeTrue(temp.getFileSystem().supportedFileAttributeViews().contains("posix"), "POSIX permissions unavailable");
        Path file = write(temp, ENTRY, bytes("abc"));
        var old = Files.getPosixFilePermissions(file);
        try {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("---------"));
            assumeFalse(Files.isReadable(file), "Effective user can bypass permission bits");
            failure(verifier.verify(temp, manifest(claim(ENTRY, 3, ABC))), SOURCE_FILE_UNREADABLE, ENTRY);
        } finally {
            Files.setPosixFilePermissions(file, old);
        }
    }

    @Test
    void unreadableRootWhenPermissionEnforced() throws Exception {
        assumeTrue(temp.getFileSystem().supportedFileAttributeViews().contains("posix"), "POSIX permissions unavailable");
        Path root = Files.createDirectory(temp.resolve("root"));
        write(root, "a", bytes("abc"));
        var old = Files.getPosixFilePermissions(root);
        try {
            Files.setPosixFilePermissions(root, PosixFilePermissions.fromString("--x------"));
            assumeFalse(Files.isReadable(root), "Effective user can bypass permission bits");
            failure(verifier.verify(root, manifest(claim("a", 3, ABC))), SOURCE_ROOT_UNREADABLE, null);
        } finally {
            Files.setPosixFilePermissions(root, old);
        }
    }

    @Test
    void unreadableIntermediateDirectoryWhenPermissionEnforced() throws Exception {
        assumeTrue(temp.getFileSystem().supportedFileAttributeViews().contains("posix"), "POSIX permissions unavailable");
        write(temp, ENTRY, bytes("abc"));
        Path dir = temp.resolve("src");
        var old = Files.getPosixFilePermissions(dir);
        try {
            Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("--x------"));
            assumeFalse(Files.isReadable(dir), "Effective user can bypass permission bits");
            failure(verifier.verify(temp, manifest(claim(ENTRY, 3, ABC))), SOURCE_FILE_UNREADABLE, ENTRY);
        } finally {
            Files.setPosixFilePermissions(dir, old);
        }
    }

    @Test
    @Timeout(10)
    void fifoIsRejectedWithoutBlockingOnRead() throws Exception {
        assumeTrue(temp.getFileSystem().supportedFileAttributeViews().contains("posix"), "POSIX filesystem required");
        Path fifo = temp.resolve("fifo");
        Process process;
        try {
            process = new ProcessBuilder("mkfifo", fifo.toString()).start();
        } catch (IOException exception) {
            assumeTrue(false, "mkfifo unavailable");
            return;
        }
        try {
            assertTrue(process.waitFor(5, TimeUnit.SECONDS));
            assumeTrue(process.exitValue() == 0, "Cannot create FIFO");
            failure(verifier.verify(temp, manifest(claim("fifo", 0, EMPTY))), SOURCE_NOT_REGULAR_FILE, "fifo");
        } finally {
            process.destroyForcibly();
        }
    }
}
