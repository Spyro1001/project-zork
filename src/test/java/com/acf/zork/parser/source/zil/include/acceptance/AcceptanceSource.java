package com.acf.zork.parser.source.zil.include.acceptance;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.include.IncludeResolutionResult;
import com.acf.zork.parser.source.zil.include.ResolvedSource;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.verification.SourceVerificationResult;
import com.acf.zork.parser.source.zil.verification.SourceVerifier;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

/** Synthetic fixtures using only public production contracts, not include implementation helpers. */
final class AcceptanceSource {
    static final ToolIdentity TOOL = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0",
            new GitRevision("4".repeat(40)));

    private AcceptanceSource() {}

    static SourcePath path(String name) { return new SourcePath(name); }

    static SourceFileEntry entry(String name, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        try {
            var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            return new SourceFileEntry(path(name), bytes.length, new Sha256Digest(digest));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    static VerifiedSource verify(Path root, String main, Map<String, String> contents) throws IOException {
        return verify(root, main, contents, List.copyOf(contents.keySet()), List.copyOf(contents.keySet()));
    }

    static VerifiedSource verify(Path root, String main, Map<String, String> contents,
                                 List<String> manifestOrder, List<String> creationOrder) throws IOException {
        var entries = new ArrayList<SourceFileEntry>();
        for (String name : manifestOrder) entries.add(entry(name, contents.get(name)));
        for (String name : creationOrder) {
            Path file = root.resolve(name);
            Files.createDirectories(file.getParent());
            Files.writeString(file, contents.get(name), StandardCharsets.UTF_8);
        }
        var manifest = new SourceManifest(1, new ZilParseRequest(
                new SourceRevision("https://example.test/acceptance-synthetic", new GitRevision("3".repeat(40))),
                1, "000001", path(main), StandardCharsets.UTF_8, new ZilBuildOptions(Map.of())), entries);
        return assertInstanceOf(SourceVerificationResult.Success.class,
                new SourceVerifier().verify(root, manifest)).source();
    }

    static ResolvedSource success(IncludeResolutionResult result) {
        return assertInstanceOf(IncludeResolutionResult.Success.class, result).source();
    }

    static IncludeResolutionResult.Failure failure(IncludeResolutionResult result) {
        return assertInstanceOf(IncludeResolutionResult.Failure.class, result);
    }

    /** Independent line/column calculation for generated token boundaries. */
    static SourcePosition position(String text, int offset) {
        String[] lines = text.substring(0, offset).split("\\r\\n|\\r|\\n", -1);
        return new SourcePosition(offset, lines.length, lines[lines.length - 1].length() + 1);
    }

    static SourceSpan span(String file, String text, int start, int end) {
        return new SourceSpan(path(file), position(text, start), position(text, end));
    }

    static SourceSpan spanOf(String file, String text, String exact) {
        int start = text.indexOf(exact);
        if (start < 0) throw new AssertionError("Missing synthetic fixture text: " + exact);
        return span(file, text, start, start + exact.length());
    }
}
