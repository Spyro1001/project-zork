package com.acf.zork.parser.source.zil.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.acf.zork.parser.source.zil.verification.SourceVerificationCode.*;
import static com.acf.zork.parser.source.zil.verification.VerificationFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

class SourceVerificationIsolationTest {
    @TempDir Path temp;
    private final SourceVerifier verifier = new SourceVerifier();

    @ParameterizedTest
    @ValueSource(ints = {2, 4, 8, 16})
    @Timeout(30)
    void mixedConcurrentInvocationsUseOnlyTheirOwnRootManifestAndState(int threads) throws Exception {
        Path a = Files.createDirectory(temp.resolve("a"));
        Path b = Files.createDirectory(temp.resolve("b"));
        Path c = Files.createDirectory(temp.resolve("c"));
        write(a, ENTRY, bytes("abc"));
        write(b, ENTRY, bytes("xyz"));
        var abc = manifest(claim(ENTRY, 3, ABC));
        var xyz = manifest(entry(ENTRY, bytes("xyz")));
        var ar = verifier.verify(a, abc);
        var br = verifier.verify(b, xyz);
        var ad = verifier.verify(a, xyz);
        var bd = verifier.verify(b, abc);
        var missing = verifier.verify(c, abc);
        assertInstanceOf(SourceVerificationResult.Success.class, ar);
        assertInstanceOf(SourceVerificationResult.Success.class, br);
        failure(ad, SOURCE_DIGEST_MISMATCH, ENTRY);
        failure(bd, SOURCE_DIGEST_MISMATCH, ENTRY);
        failure(missing, SOURCE_FILE_NOT_FOUND, ENTRY);
        var jobs = new ArrayList<Callable<Void>>();
        for (int worker = 0; worker < threads * 2; worker++) {
            int id = worker;
            Path unique = Files.createDirectory(temp.resolve("worker-" + worker));
            byte[] text = bytes("worker-" + worker + " 雪" + "\r\n");
            write(unique, ENTRY, text);
            var uniqueManifest = manifest(entry(ENTRY, text));
            var reference = verifier.verify(unique, uniqueManifest);
            jobs.add(() -> {
                for (int i = 0; i < 10; i++) {
                    assertEquals(ar, verifier.verify(a, abc), "worker " + id);
                    assertEquals(ad, verifier.verify(a, xyz));
                    assertEquals(br, verifier.verify(b, xyz));
                    assertEquals(bd, verifier.verify(b, abc));
                    assertEquals(missing, verifier.verify(c, abc));
                    assertEquals(reference, verifier.verify(unique, uniqueManifest));
                }
                return null;
            });
        }
        try (var pool = Executors.newFixedThreadPool(threads)) {
            for (var result : pool.invokeAll(jobs, 25, TimeUnit.SECONDS)) {
                assertFalse(result.isCancelled(), "Concurrent verification timed out");
                result.get();
            }
        }
    }

    @Test
    void successiveFailuresAndSuccessDoNotLeakState() throws Exception {
        var m = manifest(claim(ENTRY, 3, ABC));
        Files.createDirectories(temp.resolve(ENTRY).getParent());
        var missing = verifier.verify(temp, m);
        Path file = write(temp, ENTRY, bytes("abc"));
        var reference = verifier.verify(temp, m);
        for (String invalid : List.of("", "xyz", "abc\n")) {
            write(temp, ENTRY, bytes(invalid));
            assertInstanceOf(SourceVerificationResult.Failure.class, verifier.verify(temp, m));
            write(temp, ENTRY, bytes("abc"));
            assertEquals(reference, verifier.verify(temp, m));
        }
        Files.delete(file);
        assertEquals(missing, verifier.verify(temp, m));
    }
}
