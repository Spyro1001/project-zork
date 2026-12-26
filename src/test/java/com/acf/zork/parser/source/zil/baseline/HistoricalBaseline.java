package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.manifest.SourceManifestCodec;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/** Reviewed metadata only; never derive expected fingerprints from a checkout. */
final class HistoricalBaseline {
    static final String RESOURCE = "/zil/manifest/zork1-r119-880429.json";
    static final String ROOT_PROPERTY = "zork.source.root";
    static final String MANIFEST_SHA256 = "63ee47da46ea536a66c32f599d50724a902b31267ef05db72287ef556e204e33";

    private HistoricalBaseline() {}

    /** Independent reference transcribed from Task 2d's authoritative raw fingerprints. */
    static SourceManifest reviewedManifest() {
        var source = new ZilParseRequest(
                new SourceRevision("https://github.com/historicalsource/zork1",
                        new GitRevision("97b7b3d68c075dd9af7da499c3e9690ada3471fd")),
                119, "880429", new SourcePath("zork1.zil"), StandardCharsets.US_ASCII,
                new ZilBuildOptions(Map.of()));
        return new SourceManifest(1, source, List.of(
                entry("1actions.zil", 131_099,
                        "94be62a8e11e488e866dc1fc126d63bcf2674fa1fd3710cca1d8d01cb3fb4f8b"),
                entry("1dungeon.zil", 70_045,
                        "8e223dc75ce64cff8542266101742ea73774533787c5257e8df4a262e4f02766"),
                entry("gclock.zil", 1_596,
                        "92c4d66f18eeba8de1497215a0e17ade6c2cf1e5e050f016cf99160e41b154c6"),
                entry("gglobals.zil", 7_959,
                        "5945abfeeff71cd2b2088653c7572d3c72bf14d5af65c41b4425d945a6bb6e0a"),
                entry("gmacros.zil", 3_945,
                        "d665c73e9231429a772877357fd56d57c946838a5260a74f705c2dc898ebd8f5"),
                entry("gmain.zil", 8_401,
                        "712e27ab29d36f3d36c7994ec6d41011cb869990d8780a03bb2ee8148d3f1740"),
                entry("gparser.zil", 42_915,
                        "5c996d3048925ac8781a00c56ce66ec2e58df2c075cc587bceef6355b5c9c1a1"),
                entry("gsyntax.zil", 17_933,
                        "b0f0b4de6068bb85cf96306a16e07f410518669d12260682d3ac71e2e42b5621"),
                entry("gverbs.zil", 60_681,
                        "e1150d6300e262f774b59fe96f8139980dfad3c41f0e93f3af49140b5f57e74e"),
                entry("zork1.zil", 625,
                        "12bbbe01a0df6f542b06145abdc28a42591bd8333f02cc6761501b1ef018e104")
        ));
    }

    private static SourceFileEntry entry(String path, long size, String digest) {
        return new SourceFileEntry(new SourcePath(path), size, new Sha256Digest(digest));
    }

    static byte[] manifestBytes() throws IOException {
        try (var stream = HistoricalBaseline.class.getResourceAsStream(RESOURCE)) {
            if (stream == null) {
                throw new IOException("Missing committed historical manifest: " + RESOURCE);
            }
            return stream.readAllBytes();
        }
    }

    /** Integration tests refuse an edited golden even when the external files match it. */
    static SourceManifest loadReviewed() throws IOException {
        return validateReviewed(manifestBytes());
    }

    static SourceManifest validateReviewed(byte[] bytes) {
        var codec = new SourceManifestCodec();
        var manifest = codec.read(bytes);
        require(reviewedManifest().equals(manifest), "Manifest differs from Task 2d evidence");
        require(Arrays.equals(bytes, codec.write(manifest)), "Manifest is not byte-canonical");
        require(MANIFEST_SHA256.equals(sha256(bytes)), "Manifest SHA-256 differs from reviewed golden");
        return manifest;
    }

    static Path requireRoot(String property) {
        if (property == null || property.isBlank()) {
            throw new IllegalArgumentException("Historical verification requires -D" + ROOT_PROPERTY
                    + "=<external checkout directory>");
        }
        Path root = Path.of(property);
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Historical source root must be an existing local directory (not a link)");
        }
        return root.toAbsolutePath().normalize();
    }

    static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
