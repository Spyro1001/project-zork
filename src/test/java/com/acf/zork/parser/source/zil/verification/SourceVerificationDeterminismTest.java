package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerificationDeterminismTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L, 2L, 3L, 4L, 5L, 7L, 8L, 42L, 119L, 12345L, 880429L, -1L})
    void generatedInventoryIndependentOfCreationOrderLocationAndManifestRoundTrip(long seed) throws Exception {
        Path a = Files.createDirectory(temp.resolve("a"));
        Path b = Files.createDirectory(temp.resolve("b"));
        var random = new Random(seed);
        var entries = new ArrayList<SourceFileEntry>();
        var contents = new java.util.HashMap<String, String>();
        for (int i = 0; i < 12; i++) {
            String name = "dir-" + i % 3 + "/file-" + i;
            String text = "seed " + seed + "\r\n" + random.nextLong() + "\t雪";
            contents.put(name, text);
            entries.add(entry(name, bytes(text)));
            write(a, name, bytes(text));
        }
        var m = manifest(entries.toArray(SourceFileEntry[]::new));
        var reference = verifier.verify(a, m);
        assertInstanceOf(SourceVerificationResult.Success.class, reference);
        Collections.shuffle(entries, random);
        for (var e : entries) {
            Path file = write(b, e.path().value(), bytes(contents.get(e.path().value())));
            Files.setLastModifiedTime(file, FileTime.fromMillis(1234567890));
        }
        write(b, "ignored/extra.zil", hex("c0af"));
        Files.createDirectory(b.resolve("unrelated-directory"));
        var codec = new SourceManifestCodec();
        var reordered = manifest(m.source().encoding(), m.source().entryPath().value(), entries.toArray(SourceFileEntry[]::new));
        assertEquals(m, reordered);
        var decoded = codec.read(codec.write(reordered));
        assertEquals(reference, verifier.verify(b, decoded));
        assertEquals(reference.hashCode(), verifier.verify(b, decoded).hashCode());
        Path relocated = Files.move(b, temp.resolve("relocated"));
        assertEquals(reference, verifier.verify(relocated, decoded));
        for (int i = 0; i < 5; i++) {
            assertEquals(reference, new SourceVerifier().verify(relocated, decoded));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"xbc", "axc", "abx", "ABC", "", "abc\n", "ab", "abc\r\n", "a c", "a\tc"})
    void mutationAndRestorationFollowManifestNotLocation(String changed) throws Exception {
        write(temp, ENTRY, bytes("abc"));
        var old = manifest(claim(ENTRY, 3, ABC));
        var success = verifier.verify(temp, old);
        write(temp, ENTRY, bytes(changed));
        var code = bytes(changed).length == 3 ? SOURCE_DIGEST_MISMATCH : SOURCE_LENGTH_MISMATCH;
        var rejected = verifier.verify(temp, old);
        failure(rejected, code, ENTRY);
        assertEquals(rejected, verifier.verify(temp, old));
        var updated = manifest(entry(ENTRY, bytes(changed)));
        assertEquals(changed, success(verifier.verify(temp, updated)).entryPoint().text());
        assertNotEquals(success, verifier.verify(temp, updated));
        write(temp, ENTRY, bytes("abc"));
        assertEquals(success, verifier.verify(temp, old));
    }

    @Test
    @Timeout(20)
    void wideInventoryKeepsCanonicalOrder() throws Exception {
        var entries = new ArrayList<SourceFileEntry>();
        for (int i = 399; i >= 0; i--) {
            String name = "dir-" + i % 20 + "/file-" + i;
            write(temp, name, new byte[0]);
            entries.add(claim(name, 0, EMPTY));
        }
        var m = manifest(entries.toArray(SourceFileEntry[]::new));
        var v = success(verifier.verify(temp, m));
        assertEquals(m.files(), v.files().stream().map(VerifiedSourceFile::entry).toList());
        assertEquals(v, success(verifier.verify(temp, m)));
    }
}
