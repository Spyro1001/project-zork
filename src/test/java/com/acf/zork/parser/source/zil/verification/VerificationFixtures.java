package com.acf.zork.parser.source.zil.verification;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

final class VerificationFixtures {
    static final String ENTRY = "src/main.zil";
    static final String EMPTY = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    static final String ABC = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    private VerificationFixtures() {}

    static SourcePath path(String path) {
        return new SourcePath(path);
    }

    static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    static byte[] hex(String hex) {
        return HexFormat.of().parseHex(hex);
    }

    // For generated, non-known-answer cases only. Independent fixed vectors
    // in SourceDigestVerificationTest guard against a shared algorithm mistake.
    static String hash(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new AssertionError(exception);
        }
    }

    static SourceFileEntry entry(String path, byte[] bytes) {
        return claim(path, bytes.length, hash(bytes));
    }

    static SourceFileEntry claim(String path, long length, String digest) {
        return new SourceFileEntry(path(path), length, new Sha256Digest(digest));
    }

    static SourceManifest manifest(Charset charset, String entryPoint, SourceFileEntry... entries) {
        return new SourceManifest(1, new ZilParseRequest(
                new SourceRevision("https://example.test/Synthetic", new GitRevision("1".repeat(40))),
                1, "000123", path(entryPoint), charset, new ZilBuildOptions(Map.of())), List.of(entries));
    }

    static SourceManifest manifest(SourceFileEntry... entries) {
        return manifest(StandardCharsets.UTF_8, entries[0].path().value(), entries);
    }

    static Path write(Path root, String path, byte[] bytes) throws IOException {
        Path target = root.resolve(path);
        Files.createDirectories(target.getParent());
        return Files.write(target, bytes);
    }

    static VerifiedSource success(SourceVerificationResult result) {
        return assertInstanceOf(SourceVerificationResult.Success.class, result).source();
    }

    static List<SourceVerificationFailure> failures(SourceVerificationResult result) {
        return assertInstanceOf(SourceVerificationResult.Failure.class, result).failures();
    }

    static SourceVerificationFailure failure(SourceVerificationResult result, SourceVerificationCode code, String path) {
        var all = failures(result);
        assertEquals(1, all.size());
        var actual = all.getFirst();
        assertEquals(code, actual.code(), actual.detail());
        assertEquals(path == null ? java.util.Optional.empty() : java.util.Optional.of(path(path)), actual.path());
        assertFalse(actual.detail().isBlank());
        return actual;
    }

    static byte[] append(byte[] first, byte[] second) {
        var combined = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, combined, first.length, second.length);
        return combined;
    }
}
