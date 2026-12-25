package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.location.SourcePath;

import java.io.IOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;

/** Resolve exact physical names in a stationary checkout. Never follow manifest-path links. */
final class SourcePathResolver {
    private SourcePathResolver() {}

    static Path root(Path supplied) throws VerificationException {
        try {
            Path absolute = supplied.toAbsolutePath().normalize();
            var attributes = attributes(absolute);
            if (attributes.isSymbolicLink()) {
                throw rootFailure(SOURCE_ROOT_SYMBOLIC_LINK, "Source root must not be a symbolic link");
            }
            if (!attributes.isDirectory()) {
                throw rootFailure(SOURCE_ROOT_NOT_DIRECTORY, "Source root must be a directory");
            }
            Path real = absolute.toRealPath();
            // Also reject a root directory alias (for example, a junction), while
            // allowing the caller's enclosing directories to resolve to the real parent.
            Path parent = absolute.getParent();
            if (parent != null && !real.equals(parent.toRealPath().resolve(absolute.getFileName()))) {
                throw rootFailure(SOURCE_ROOT_SYMBOLIC_LINK, "Source root must not redirect to another directory");
            }
            // Acquire a directory stream to establish accessibility, without reading unrelated files.
            try (var ignored = Files.newDirectoryStream(real)) {
                return real;
            }
        } catch (NoSuchFileException exception) {
            throw rootFailure(SOURCE_ROOT_NOT_FOUND, "Source root does not exist");
        } catch (IOException | SecurityException | UnsupportedOperationException exception) {
            throw rootFailure(SOURCE_ROOT_UNREADABLE, "Cannot access source root");
        }
    }

    static Path resolve(Path realRoot, SourcePath path) throws VerificationException {
        String[] components = path.value().split("/");
        Path current = realRoot;
        try {
            for (int i = 0; i < components.length; i++) {
                String name = components[i];
                // The JSON codec rejects unpaired surrogates, but the domain path
                // can also be constructed directly. Do not let a provider repair one.
                if (name.codePoints().anyMatch(cp -> cp >= Character.MIN_SURROGATE && cp <= Character.MAX_SURROGATE)) {
                    throw fileFailure(SOURCE_PATH_UNREPRESENTABLE, path, "Path component is not valid Unicode");
                }
                Path component = realRoot.getFileSystem().getPath(name);
                if (component.isAbsolute() || component.getRoot() != null
                        || component.getNameCount() != 1 || !name.equals(component.toString())) {
                    throw fileFailure(SOURCE_PATH_UNREPRESENTABLE, path, "Path component cannot be represented exactly");
                }
                Path candidate = current.resolve(component);
                if (!candidate.normalize().startsWith(realRoot)) {
                    throw fileFailure(SOURCE_PATH_ESCAPE, path, "Path escapes source root");
                }
                boolean exact = false;
                boolean caseVariant = false;
                try (var entries = Files.newDirectoryStream(current)) {
                    for (var entry : entries) {
                        String actual = entry.getFileName().toString();
                        if (name.equals(actual)) {
                            exact = true;
                            break;
                        }
                        caseVariant |= name.equalsIgnoreCase(actual);
                    }
                }
                if (!exact) {
                    if (caseVariant) {
                        throw fileFailure(SOURCE_PATH_CASE_MISMATCH, path, "Directory entry case differs at component " + (i + 1));
                    }
                    throw fileFailure(SOURCE_FILE_NOT_FOUND, path, "Missing directory entry at component " + (i + 1));
                }
                var attributes = attributes(candidate);
                if (attributes.isSymbolicLink()) {
                    throw fileFailure(SOURCE_SYMBOLIC_LINK, path, "Symbolic link at component " + (i + 1));
                }
                boolean last = i == components.length - 1;
                if (last && !attributes.isRegularFile()) {
                    throw fileFailure(SOURCE_NOT_REGULAR_FILE, path, "Source entry must be a regular file");
                }
                if (!last && !attributes.isDirectory()) {
                    throw fileFailure(SOURCE_PARENT_NOT_DIRECTORY, path, "Intermediate component is not a directory at component " + (i + 1));
                }
                Path real = candidate.toRealPath();
                if (!real.startsWith(realRoot)) {
                    throw fileFailure(SOURCE_PATH_ESCAPE, path, "Physical path escapes source root");
                }
                if (!real.equals(candidate)) {
                    throw fileFailure(SOURCE_SYMBOLIC_LINK, path, "Redirected path at component " + (i + 1));
                }
                current = real;
            }
            return current;
        } catch (InvalidPathException exception) {
            throw fileFailure(SOURCE_PATH_UNREPRESENTABLE, path, "Path component cannot be represented by this filesystem");
        } catch (NoSuchFileException exception) {
            throw fileFailure(SOURCE_FILE_NOT_FOUND, path, "Source entry does not exist");
        } catch (IOException | DirectoryIteratorException | SecurityException | UnsupportedOperationException exception) {
            throw fileFailure(SOURCE_FILE_UNREADABLE, path, "Cannot resolve source entry");
        }
    }

    private static BasicFileAttributes attributes(Path path) throws IOException {
        return Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    }

    private static VerificationException rootFailure(SourceVerificationCode code, String detail) {
        return new VerificationException(SourceVerificationFailure.root(code, detail));
    }

    static VerificationException fileFailure(SourceVerificationCode code, SourcePath path, String detail) {
        return new VerificationException(SourceVerificationFailure.file(code, path, detail));
    }
}
