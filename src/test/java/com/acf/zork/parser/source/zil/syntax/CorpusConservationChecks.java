package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SourceDiagnostic;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/** Independent, test-only conservation oracles. Failures never render tokens, trees or source. */
public final class CorpusConservationChecks {
    private static final Pattern NEWLINE = Pattern.compile("\\r\\n|\\r|\\n");
    private static final Pattern WHITESPACE = Pattern.compile("[ \\t\\r\\n\\f]*");

    private CorpusConservationChecks() {}

    /** A failure whose message is explicitly safe to include in historical build output. */
    public static final class Violation extends AssertionError {
        private Violation(String message) { super(message); }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new Violation(message);
    }

    /** Independently derive line boundaries, excluding the interior of a CRLF pair. */
    static SourcePosition[] positions(String source) {
        var positions = new SourcePosition[source.length() + 1];
        var newline = NEWLINE.matcher(source);
        int start = 0;
        int line = 1;
        while (newline.find()) {
            for (int i = start; i <= newline.start(); i++) {
                positions[i] = new SourcePosition(i, line, i - start + 1);
            }
            start = newline.end();
            line++;
        }
        for (int i = start; i <= source.length(); i++) {
            positions[i] = new SourcePosition(i, line, i - start + 1);
        }
        return positions;
    }

    private static void span(SourcePath path, SourcePosition[] positions, SourceSpan span) {
        require(path.equals(span.sourcePath()), "Source path differs");
        require(span.start().offset() >= 0 && span.end().offset() < positions.length,
                "Span outside decoded extent");
        require(span.start().equals(positions[span.start().offset()])
                && span.end().equals(positions[span.end().offset()]), "Incorrect physical coordinates");
    }

    public static void assertLexicalCoverage(SourcePath path, String source, LexResult lexical) {
        lexicalCoverage(path, source, positions(source), lexical);
    }

    private static void lexicalCoverage(SourcePath path, String source, SourcePosition[] positions,
                                        LexResult lexical) {
        int previousEnd = 0;
        var tokens = lexical.tokens();
        require(!tokens.isEmpty(), "Missing EOF");
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            var span = token.span();
            span(path, positions, span);
            int start = span.start().offset();
            int end = span.end().offset();
            require(start >= previousEnd, "Overlapping or reordered token at index " + i);
            require(WHITESPACE.matcher(source).region(previousEnd, start).matches(),
                    "Unaccounted source at offset " + previousEnd);
            require(token.lexeme().length() == end - start
                    && source.regionMatches(start, token.lexeme(), 0, end - start),
                    "Token spelling differs at index " + i);
            if (i == tokens.size() - 1) {
                require(token.type() == TokenType.EOF && start == source.length()
                        && start == end && token.lexeme().isEmpty(), "Invalid terminal EOF");
            } else {
                require(token.type() != TokenType.EOF && end > start, "Invalid nonterminal token");
            }
            previousEnd = end;
        }
    }

    /** Compare ordered occurrences, not record equality. */
    public static void assertOccurrences(List<?> expected, List<?> actual) {
        require(expected.size() == actual.size(), "Occurrence count differs");
        for (int i = 0; i < expected.size(); i++) {
            require(expected.get(i) == actual.get(i), "Occurrence identity differs at index " + i);
        }
    }

    public static void assertTokenIdentity(LexResult lexical, SyntaxDocument document) {
        List<Token> flattened = new ArrayList<>();
        document.expressions().forEach(node -> flatten(node, flattened));
        flattened.add(document.eof());
        assertOccurrences(lexical.tokens(), flattened);
    }

    private static void flatten(SyntaxNode node, List<Token> tokens) {
        switch (node) {
            case AtomNode atom -> tokens.add(atom.token());
            case PrefixNode prefix -> {
                tokens.add(prefix.prefix());
                flatten(prefix.operand(), tokens);
            }
            case TypedNode typed -> {
                tokens.add(typed.marker());
                tokens.add(typed.designator());
                flatten(typed.operand(), tokens);
            }
            case CompoundNode compound -> {
                tokens.add(compound.opening());
                compound.children().forEach(child -> flatten(child, tokens));
                tokens.add(compound.closing());
            }
        }
    }

    /** Complete verification for either success or failure, using a pre-parse token snapshot. */
    public static void check(SourcePath path, String source, LexResult lexical,
                             List<Token> original, ParseResult result) {
        require(lexical == result.lexResult(), "Original lexical result not retained");
        assertOccurrences(original, result.lexResult().tokens());
        var positions = positions(source);
        lexicalCoverage(path, source, positions, lexical);

        // Independently construct the documented order: native lexical occurrences first,
        // native syntax occurrences second, stable ordering by primary start then end.
        List<SourceDiagnostic> expected = new ArrayList<>(lexical.diagnostics());
        expected.addAll(result.syntaxDiagnostics());
        for (var finding : expected) {
            span(path, positions, finding.span());
            if (finding instanceof SyntaxDiagnostic syntax) {
                syntax.relatedSpan().ifPresent(related -> span(path, positions, related));
            }
        }
        expected.sort(Comparator.comparingInt((SourceDiagnostic d) -> d.span().start().offset())
                .thenComparingInt(d -> d.span().end().offset()));
        assertOccurrences(expected, result.diagnostics());
        boolean lexicalErrors = lexical.diagnostics().stream()
                .anyMatch(d -> d.severity() == DiagnosticSeverity.ERROR);
        boolean syntaxErrors = result.syntaxDiagnostics().stream()
                .anyMatch(d -> d.severity() == DiagnosticSeverity.ERROR);
        require(lexicalErrors == result.hasLexicalErrors() && syntaxErrors == result.hasSyntaxErrors(),
                "Stage error status disagrees with findings");
        boolean errors = lexicalErrors || syntaxErrors;
        require(errors == result.hasErrors(), "Error status disagrees with findings");
        require(errors != result.document().isPresent(), "Incorrect document acceptance");
        if (result.document().isEmpty()) return;

        var document = result.document().orElseThrow();
        assertTokenIdentity(lexical, document);
        require(document.span().equals(new SourceSpan(path, positions[0], positions[source.length()])),
                "Document extent differs");
        ordered(document.expressions(), document.span(), document.eof().span().start().offset());
        for (var child : document.expressions()) node(path, positions, child);
    }

    private static void node(SourcePath path, SourcePosition[] positions, SyntaxNode node) {
        SourceSpan whole = node.span();
        span(path, positions, whole);
        switch (node) {
            case AtomNode atom -> require(atom.token().span().equals(whole), "Atom extent differs");
            case PrefixNode prefix -> {
                require(prefix.prefix().span().start().equals(whole.start())
                        && prefix.operand().span().end().equals(whole.end()), "Prefix extent differs");
                require(prefix.prefix().span().end().offset() <= prefix.operand().span().start().offset(),
                        "Prefix overlaps operand");
                node(path, positions, prefix.operand());
            }
            case TypedNode typed -> {
                var marker = typed.marker().span();
                var designator = typed.designator().span();
                var operand = typed.operand().span();
                span(path, positions, marker);
                span(path, positions, designator);
                require(typed.marker().type() == TokenType.HASH
                        && typed.designator().type() == TokenType.SYMBOL, "Invalid typed token categories");
                require(marker.start().equals(whole.start()) && operand.end().equals(whole.end()),
                        "Typed expression extent differs");
                require(marker.end().offset() <= designator.start().offset()
                        && designator.end().offset() <= operand.start().offset(), "Typed expression overlaps");
                node(path, positions, typed.operand());
            }
            case CompoundNode compound -> {
                require(compound.opening().span().start().equals(whole.start())
                        && compound.closing().span().end().equals(whole.end()), "Compound extent differs");
                ordered(compound.children(), whole, compound.closing().span().start().offset());
                for (var child : compound.children()) {
                    require(compound.opening().span().end().offset() <= child.span().start().offset(),
                            "Child overlaps opening delimiter");
                    node(path, positions, child);
                }
            }
        }
    }

    private static void ordered(List<SyntaxNode> children, SourceSpan parent, int lastBoundary) {
        int previousEnd = parent.start().offset();
        for (var child : children) {
            var span = child.span();
            require(parent.sourcePath().equals(span.sourcePath())
                    && previousEnd <= span.start().offset() && span.end().offset() <= lastBoundary,
                    "Child outside parent or out of order");
            previousEnd = span.end().offset();
        }
    }
}
