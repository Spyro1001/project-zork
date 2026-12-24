package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.diagnostic.Diagnostic;
import com.acf.zork.parser.source.diagnostic.DiagnosticSeverity;
import com.acf.zork.parser.source.diagnostic.SyntaxDiagnostic;
import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** End-to-end test oracles; never call production invariant or grammar helpers. */
final class ParserFixtureChecks {
    private static final Pattern NEWLINE = Pattern.compile("\\r\\n|\\r|\\n");
    private static final Pattern WHITESPACE = Pattern.compile("[ \\t\\r\\n\\f]*");

    private ParserFixtureChecks() {
    }

    record Input(SourcePath path, String source) {
        LexResult lex() {
            return new Lexer().lex(path, source);
        }

        Input withSource(String changed) {
            return new Input(path, changed);
        }
    }

    static Input fixture(String relative) {
        var path = new SourcePath("zil/" + relative);
        try (var stream = ParserFixtureChecks.class.getResourceAsStream("/" + path.value())) {
            if (stream == null) {
                throw new IllegalArgumentException("Missing fixture " + path);
            }
            return new Input(path, new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Input synthetic(String name, String source) {
        return new Input(new SourcePath("synthetic/" + name + ".zil"), source);
    }

    /** An independent line-boundary oracle over UTF-16 indices, not a lexer cursor. */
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

    static SourceSpan span(Input input, int offset, int length) {
        var positions = positions(input.source());
        return new SourceSpan(input.path(), positions[offset], positions[offset + length]);
    }

    static void assertSpan(Input input, SourcePosition[] positions, SourceSpan span) {
        assertEquals(input.path(), span.sourcePath());
        assertTrue(span.start().offset() >= 0);
        assertTrue(span.end().offset() <= input.source().length());
        assertEquals(positions[span.start().offset()], span.start());
        assertEquals(positions[span.end().offset()], span.end());
    }

    /** Every UTF-16 unit is in its original token or in an explicitly allowed gap.
     * EOF is the final zero-width token and includes the trailing whitespace in extent. */
    static void assertLexicalCoverage(Input input, LexResult lexical) {
        var positions = positions(input.source());
        int previousEnd = 0;
        var tokens = lexical.tokens();
        assertFalse(tokens.isEmpty());
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            var span = token.span();
            assertSpan(input, positions, span);
            int start = span.start().offset();
            int end = span.end().offset();
            assertTrue(start >= previousEnd);
            assertTrue(WHITESPACE.matcher(input.source()).region(previousEnd, start).matches(),
                    "Unaccounted source at " + previousEnd);
            assertEquals(input.source().substring(start, end), token.lexeme());
            if (i == tokens.size() - 1) {
                assertEquals(TokenType.EOF, token.type());
                assertEquals(input.source().length(), start);
                assertEquals(start, end);
                assertEquals("", token.lexeme());
            } else {
                assertNotEquals(TokenType.EOF, token.type());
                assertTrue(end > start);
            }
            previousEnd = end;
        }
    }

    static SyntaxDocument assertSuccess(Input input, LexResult lexical, ParseResult result) {
        assertSame(lexical, result.lexResult());
        assertFalse(result.hasErrors(), input.path().toString());
        assertEquals(List.of(), result.diagnostics());
        var document = result.document().orElseThrow();
        ParserTreeAssertions.assertTokenIdentity(lexical, document);
        assertLexicalCoverage(input, lexical);
        var positions = positions(input.source());
        assertEquals(new SourceSpan(input.path(), positions[0], positions[input.source().length()]), document.span());
        assertOrdered(document.expressions(), document.span(), document.eof().span().start().offset());
        for (var expression : document.expressions()) {
            assertNode(input, positions, expression);
        }
        return document;
    }

    static SyntaxDocument parseSuccess(Input input) {
        LexResult lexical = input.lex();
        return assertSuccess(input, lexical, new Parser().parse(lexical));
    }

    /** Independently check exact node boundaries, parent containment and sibling order. */
    private static void assertNode(Input input, SourcePosition[] positions, SyntaxNode node) {
        SourceSpan whole = node.span();
        assertSpan(input, positions, whole);
        switch (node) {
            case AtomNode atom -> assertEquals(atom.token().span(), whole);
            case PrefixNode prefix -> {
                assertEquals(prefix.prefix().span().start(), whole.start());
                assertEquals(prefix.operand().span().end(), whole.end());
                assertTrue(prefix.prefix().span().end().offset() <= prefix.operand().span().start().offset());
                assertNode(input, positions, prefix.operand());
            }
            case CompoundNode compound -> {
                assertEquals(compound.opening().span().start(), whole.start());
                assertEquals(compound.closing().span().end(), whole.end());
                assertOrdered(compound.children(), whole, compound.closing().span().start().offset());
                for (var child : compound.children()) {
                    assertTrue(compound.opening().span().end().offset() <= child.span().start().offset());
                    assertNode(input, positions, child);
                }
            }
        }
    }

    private static void assertOrdered(List<SyntaxNode> children, SourceSpan parent, int lastBoundary) {
        int previousEnd = parent.start().offset();
        for (var child : children) {
            var span = child.span();
            assertEquals(parent.sourcePath(), span.sourcePath());
            assertTrue(previousEnd <= span.start().offset());
            assertTrue(span.end().offset() <= lastBoundary);
            previousEnd = span.end().offset();
        }
    }

    /** Failed results retain the complete original stream, not a partial tree or
     * separate ledger claiming which tokens were consumed versus drained. */
    static void assertFailure(Input input, LexResult lexical, List<Token> original, ParseResult result) {
        assertTrue(result.hasErrors());
        assertTrue(result.document().isEmpty());
        assertSame(lexical, result.lexResult());
        assertEquals(original.size(), result.lexResult().tokens().size());
        for (int i = 0; i < original.size(); i++) {
            assertSame(original.get(i), result.lexResult().tokens().get(i));
        }
        assertLexicalCoverage(input, lexical);
        var positions = positions(input.source());
        int previousStart = -1;
        int previousEnd = -1;
        for (var finding : result.diagnostics()) {
            assertSpan(input, positions, finding.span());
            if (finding instanceof SyntaxDiagnostic syntax) {
                syntax.relatedSpan().ifPresent(related -> assertSpan(input, positions, related));
            }
            int start = finding.span().start().offset();
            int end = finding.span().end().offset();
            assertTrue(start > previousStart || start == previousStart && end >= previousEnd);
            previousStart = start;
            previousEnd = end;
        }
    }

    /** Full expected provenance (including ties) in consolidated diagnostic order. */
    record Finding(Enum<?> code, int offset, int length, Integer relatedOffset, int relatedLength) {
        Finding(Enum<?> code, int offset, int length) {
            this(code, offset, length, null, 0);
        }

        void check(Input input, com.acf.zork.parser.source.diagnostic.SourceDiagnostic actual) {
            if (actual instanceof SyntaxDiagnostic syntax) {
                assertEquals(code, syntax.code());
                assertEquals(relatedOffset == null ? Optional.empty()
                        : Optional.of(span(input, relatedOffset, relatedLength)), syntax.relatedSpan());
            } else {
                assertEquals(code, ((Diagnostic) actual).code());
                assertEquals(null, relatedOffset);
            }
            assertEquals(DiagnosticSeverity.ERROR, actual.severity());
            assertEquals(span(input, offset, length), actual.span());
            assertFalse(actual.message().isBlank());
        }
    }

    static void assertFindings(Input input, ParseResult result, List<Finding> expected) {
        assertEquals(expected.size(), result.diagnostics().size(), input.path().toString());
        for (int i = 0; i < expected.size(); i++) {
            expected.get(i).check(input, result.diagnostics().get(i));
        }
    }
}
