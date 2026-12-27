package com.acf.zork.parser.source.zil.include;

import com.acf.zork.parser.source.GitRevision;
import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.ToolIdentity;
import com.acf.zork.parser.source.zil.ZilBuildOptions;
import com.acf.zork.parser.source.zil.ZilParseRequest;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.manifest.Sha256Digest;
import com.acf.zork.parser.source.zil.manifest.SourceFileEntry;
import com.acf.zork.parser.source.zil.manifest.SourceManifest;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.Parser;
import com.acf.zork.parser.source.zil.verification.SourceVerificationResult;
import com.acf.zork.parser.source.zil.verification.SourceVerifier;
import com.acf.zork.parser.source.zil.verification.VerifiedSource;
import com.acf.zork.parser.source.zil.verification.VerifiedSourceFile;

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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class IncludeFixtures {
    static final ToolIdentity TOOL = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0",
            new GitRevision("2".repeat(40)));

    private IncludeFixtures() {}

    static SourcePath path(String path) {
        return new SourcePath(path);
    }

    static SourceSpan span(String path, int start, int end) {
        return new SourceSpan(path(path), new SourcePosition(start, 1, start + 1),
                new SourcePosition(end, 1, end + 1));
    }

    static IncludeOccurrence edge(String from, String to, int index) {
        return new IncludeOccurrence(index, span(from, 0, 20), span(from, 13, 16),
                path(to), IncludeLoadMode.OMITTED, Optional.empty());
    }

    static SourceManifest manifest(String entry, Map<String, String> contents) {
        List<SourceFileEntry> files = new ArrayList<>();
        contents.forEach((name, text) -> {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            try {
                var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
                files.add(new SourceFileEntry(path(name), bytes.length, new Sha256Digest(digest)));
            } catch (NoSuchAlgorithmException e) {
                throw new AssertionError(e);
            }
        });
        return new SourceManifest(1, new ZilParseRequest(
                new SourceRevision("https://example.test/synthetic", new GitRevision("1".repeat(40))),
                1, "000123", path(entry), StandardCharsets.UTF_8, new ZilBuildOptions(Map.of())), files);
    }

    static VerifiedSource verified(Path root, String entry, Map<String, String> contents) throws IOException {
        for (var item : contents.entrySet()) {
            Path file = root.resolve(item.getKey());
            Files.createDirectories(file.getParent());
            Files.writeString(file, item.getValue(), StandardCharsets.UTF_8);
        }
        return assertInstanceOf(SourceVerificationResult.Success.class,
                new SourceVerifier().verify(root, manifest(entry, contents))).source();
    }

    static ParseResult parse(VerifiedSourceFile file) {
        return parse(file.path(), file.text());
    }

    static ParseResult parse(SourcePath path, String text) {
        return new Parser().parse(new Lexer().lex(path, text));
    }

    static ResolvedDocument document(VerifiedSource verified, String path) {
        var file = verified.file(path(path)).orElseThrow();
        return new ResolvedDocument(file, parse(file));
    }

    /** Independent synthetic test fixture, not production directive recognition. */
    static IncludeOccurrence occurrence(ResolvedDocument document, int index, String target, IncludeLoadMode mode) {
        FormNode directive = assertInstanceOf(FormNode.class, document.document().expressions().get(index));
        Optional<SourceSpan> modeSpan = mode == IncludeLoadMode.OMITTED
                ? Optional.empty() : Optional.of(directive.children().get(2).span());
        return new IncludeOccurrence(index, directive.span(), directive.children().get(1).span(),
                path(target), mode, modeSpan);
    }

    static IncludeOccurrence occurrence(ResolvedDocument document, int index, String target) {
        return occurrence(document, index, target, IncludeLoadMode.OMITTED);
    }

    static ResolvedSource diamond(Path root) throws IOException {
        var source = verified(root, "a.zil", Map.of(
                "a.zil", "<INSERT-FILE \"B\">\n<OTHER>\n<INSERT-FILE \"C\" T>",
                "b.zil", "<INSERT-FILE \"D\" <>>",
                "c.zil", "<INSERT-FILE \"D\">",
                "d.zil", "<OTHER>",
                "unused.zil", ""));
        var a = document(source, "a.zil");
        var b = document(source, "b.zil");
        var c = document(source, "c.zil");
        var d = document(source, "d.zil");
        return new ResolvedSource(source, TOOL, List.of(a, b, d, c), List.of(
                occurrence(a, 0, "b.zil"), occurrence(a, 2, "c.zil", IncludeLoadMode.EXPLICIT_TRUE),
                occurrence(b, 0, "d.zil", IncludeLoadMode.EXPLICIT_FALSE), occurrence(c, 0, "d.zil")));
    }
}
