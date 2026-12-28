package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.syntax.*;
import com.acf.zork.parser.source.zil.lexer.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

import com.acf.zork.parser.source.*;
import com.acf.zork.parser.source.zil.*;
import com.acf.zork.parser.source.zil.include.*;
import com.acf.zork.parser.source.zil.manifest.*;
import com.acf.zork.parser.source.zil.verification.*;
import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;

/** Independently authored source and explicitly constructed model fixtures.
 * No production semantic recognition is used by the model tests. */
final class SemanticFixtures {
    static final SourcePath PATH = new SourcePath("test.zil");
    static final ToolIdentity TOOL = new ToolIdentity(ToolIdentity.TOOL_NAME, "1.0.0", new GitRevision("2".repeat(40)));
    private SemanticFixtures() {}

    static SourceSpan span(String path, int start, int end) {
        return new SourceSpan(new SourcePath(path), new SourcePosition(start, 1, start + 1),
                new SourcePosition(end, 1, end + 1));
    }

    static SyntaxNode node(String text) {
        return document(PATH, text).expressions().getFirst();
    }

    static SyntaxDocument document(SourcePath path, String text) {
        return new Parser().parse(new Lexer().lex(path, text)).document().orElseThrow();
    }

    static AtomNode atom(String text) { return (AtomNode) node(text); }
    static FormNode form(String text) { return (FormNode) node(text); }
    static ListNode list(String text) { return (ListNode) node(text); }
    static SourceProvenance provenance(SyntaxNode node) { return SourceProvenance.of(0, node); }

    static DeclarationCandidate candidate(DeclarationKind kind, FormNode form, int i) {
        return new DeclarationCandidate(kind, DeclarationContext.ACTIVE_TOP_LEVEL, SourceProvenance.of(i, form), form);
    }

    static DeclaredSymbol symbol(DeclarationCandidate c, int i, SymbolEligibility eligibility) {
        return new DeclaredSymbol(c.id(), c.kind().domain(), (AtomNode) c.sourceNode().children().get(i), eligibility);
    }

    static Declaration declaration(DeclarationKind kind, FormNode form, int i) {
        var c = candidate(kind, form, i);
        var symbols = kind == DeclarationKind.DIRECTIONS
                ? java.util.stream.IntStream.range(1, form.children().size()).mapToObj(j -> symbol(c, j, SymbolEligibility.ORDINARY)).toList()
                : List.of(symbol(c, 1, SymbolEligibility.ORDINARY));
        return new Declaration(c, symbols, List.of());
    }

    static Declaration declaration(DeclarationKind kind, String text) {
        return declaration(kind, form(text), 0);
    }

    static DeclaredSymbol direction(String name) {
        return declaration(DeclarationKind.DIRECTIONS, "<DIRECTIONS " + name + ">").symbols().getFirst();
    }

    static SymbolKey key(SymbolDomain domain, String name) { return new SymbolKey(domain, new SymbolName(name)); }

    static SymbolIndex index(Declaration... declarations) {
        var byKey = new LinkedHashMap<SymbolKey, List<DeclaredSymbol>>();
        for (var declaration : declarations) for (var symbol : declaration.symbols()) {
            if (symbol.eligibility() == SymbolEligibility.ORDINARY) {
                byKey.computeIfAbsent(symbol.key(), ignored -> new ArrayList<>()).add(symbol);
            }
        }
        var entries = new LinkedHashMap<SymbolKey, SymbolCandidates>();
        byKey.forEach((key, occurrences) -> entries.put(key, new SymbolCandidates(key, occurrences)));
        return new SymbolIndex(entries);
    }

    static SymbolReference reference(SymbolDomain domain, SyntaxNode node, int index) {
        var expression = new SymbolicExpression(SourceProvenance.of(index, node), node);
        return new SymbolReference(domain, expression.exactName(), expression);
    }

    static SymbolReference reference(SymbolDomain domain, String spelling) {
        return reference(domain, node(spelling), 0);
    }

    static ResolvedSource source(Path root, Map<String, String> files) throws IOException {
        var inventory = new ArrayList<SourceFileEntry>();
        for (var entry : files.entrySet()) {
            Path target = root.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            byte[] bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
            Files.write(target, bytes);
            try {
                var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
                inventory.add(new SourceFileEntry(new SourcePath(entry.getKey()), bytes.length, new Sha256Digest(digest)));
            } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
        }
        var manifest = new SourceManifest(1, new ZilParseRequest(
                new SourceRevision("https://example.test/synthetic", new GitRevision("1".repeat(40))),
                1, "000123", PATH, StandardCharsets.UTF_8, new ZilBuildOptions(Map.of())), inventory);
        var verified = assertInstanceOf(SourceVerificationResult.Success.class, new SourceVerifier().verify(root, manifest));
        return assertInstanceOf(IncludeResolutionResult.Success.class,
                new IncludeResolver().resolve(verified.source(), TOOL)).source();
    }
}
