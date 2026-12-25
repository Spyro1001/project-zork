package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class VerifiedSourceTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    @Test
    void constructorsAreNotPublic() {
        assertEquals(0, VerifiedSource.class.getConstructors().length);
        assertEquals(0, VerifiedSourceFile.class.getConstructors().length);
        assertTrue(java.lang.reflect.Modifier.isFinal(VerifiedSource.class.getModifiers()));
        assertTrue(java.lang.reflect.Modifier.isFinal(VerifiedSourceFile.class.getModifiers()));
    }

    @Test
    void nullsAndIncompleteInventoriesAreRejected() {
        var a = claim("a", 0, EMPTY);
        var z = claim("z", 3, ABC);
        var m = manifest(a, z);
        var af = new VerifiedSourceFile(a, "");
        var zf = new VerifiedSourceFile(z, "abc");
        assertThrows(NullPointerException.class, () -> new VerifiedSourceFile(null, ""));
        assertThrows(NullPointerException.class, () -> new VerifiedSourceFile(a, null));
        assertThrows(NullPointerException.class, () -> new VerifiedSource(null, List.of(af, zf)));
        assertThrows(NullPointerException.class, () -> new VerifiedSource(m, null));
        assertThrows(NullPointerException.class, () -> new VerifiedSource(m, java.util.Arrays.asList(af, null)));
        assertThrows(IllegalArgumentException.class, () -> new VerifiedSource(m, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new VerifiedSource(m, List.of(af)));
        assertThrows(IllegalArgumentException.class, () -> new VerifiedSource(m, List.of(zf, af)));
        assertThrows(IllegalArgumentException.class, () -> new VerifiedSource(m, List.of(af, af)));
        assertThrows(IllegalArgumentException.class, () -> new VerifiedSource(m, List.of(af, zf, zf)));
        assertThrows(IllegalArgumentException.class, () -> new VerifiedSource(m,
                List.of(af, new VerifiedSourceFile(claim("z", 0, EMPTY), ""))));
    }

    static Stream<Consumer<List<VerifiedSourceFile>>> mutators() {
        return Stream.of(l -> l.add(l.getFirst()), l -> l.removeFirst(), l -> l.set(0, l.getLast()),
                List::clear, l -> l.removeIf(f -> true), l -> l.replaceAll(f -> l.getLast()),
                l -> l.reversed().set(0, l.getFirst()), l -> l.subList(0, 1).clear(),
                l -> l.listIterator().add(l.getFirst()), l -> { var it = l.iterator(); it.next(); it.remove(); });
    }

    @ParameterizedTest
    @MethodSource("mutators")
    void immutableList(Consumer<List<VerifiedSourceFile>> mutate) throws Exception {
        write(temp, "a", new byte[0]);
        write(temp, "z", bytes("abc"));
        var source = success(verifier.verify(temp, manifest(claim("z", 3, ABC), claim("a", 0, EMPTY))));
        assertThrows(UnsupportedOperationException.class, () -> mutate.accept(source.files()));
        assertEquals(List.of(path("a"), path("z")), source.files().stream().map(VerifiedSourceFile::path).toList());
    }

    @Test
    void constructorDefensivelyCopiesList() {
        var e = claim("a", 0, EMPTY);
        var f = new VerifiedSourceFile(e, "");
        var input = new ArrayList<>(List.of(f));
        var source = new VerifiedSource(manifest(e), input);
        input.clear();
        assertEquals(List.of(f), source.files());
    }

    @Test
    void acquiredTextSurvivesReplacementAndDeletion() throws Exception {
        var input = write(temp, ENTRY, bytes("abc"));
        var m = manifest(claim(ENTRY, 3, ABC));
        var source = success(verifier.verify(temp, m));
        int hash = source.hashCode();
        Files.writeString(input, "xyz");
        Files.delete(input);
        assertEquals("abc", source.entryPoint().text());
        assertEquals(hash, source.hashCode());
        assertFalse(source.toString().contains("abc"));
        assertFalse(source.entryPoint().toString().contains("text=abc"));
        failure(verifier.verify(temp, m), SourceVerificationCode.SOURCE_FILE_NOT_FOUND, ENTRY);
    }

    @Test
    void valueEqualityIncludesManifestAndText() throws Exception {
        var e = entry("a", bytes("first"));
        var m = manifest(e);
        write(temp, "a", bytes("first"));
        var a = success(verifier.verify(temp, m));
        var b = success(verifier.verify(temp, m));
        assertEquals(a, b);
        assertNotSame(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(a.entryPoint(), b.entryPoint());
        assertEquals(a.entryPoint().hashCode(), b.entryPoint().hashCode());
        assertNotEquals(new VerifiedSourceFile(e, "another"), a.entryPoint());
        var changed = new SourceManifest(1,
                new com.acf.zork.parser.source.zil.ZilParseRequest(m.source().sourceRevision(), 2,
                        m.source().serial(), m.source().entryPath(), m.source().encoding(), m.source().buildOptions()), m.files());
        assertNotEquals(success(verifier.verify(temp, changed)), a);
    }
}
