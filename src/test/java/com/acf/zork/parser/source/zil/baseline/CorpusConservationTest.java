package com.acf.zork.parser.source.zil.baseline;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.CorpusConservationChecks;
import com.acf.zork.parser.source.zil.syntax.ParseResult;
import com.acf.zork.parser.source.zil.syntax.Parser;
import com.acf.zork.parser.source.zil.syntax.SyntaxDocument;
import com.acf.zork.parser.source.zil.syntax.TypedNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CorpusConservationTest {
    private static final SourcePath PATH = new SourcePath("synthetic.zil");

    @ParameterizedTest
    @ValueSource(strings = {"", "A B", " <A (B) ;<C>>\r\n", "\"😀\"\r\nA\rB\nC",
            "[ )", "<A", "'", "'xxxxxxxx", "\t\f", "#T 42", "<#T>"})
    void checksValidAndInvalidResults(String source) {
        var lexical = new Lexer().lex(PATH, source);
        var original = new ArrayList<>(lexical.tokens());
        CorpusConservationChecks.check(PATH, source, lexical, original, new Parser().parse(lexical));
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "duplicate", "reordered", "substituted"})
    void occurrenceOracleRejectsCorruptedSequence(String mutation) {
        var original = new Lexer().lex(PATH, "A A").tokens();
        var changed = new ArrayList<>(original);
        switch (mutation) {
            case "missing" -> changed.removeFirst();
            case "duplicate" -> changed.addFirst(changed.getFirst());
            case "reordered" -> java.util.Collections.swap(changed, 0, 1);
            case "substituted" -> {
                var token = original.getFirst();
                changed.set(0, new Token(token.type(), token.lexeme(), token.span()));
            }
        }
        assertThrows(AssertionError.class, () -> CorpusConservationChecks.assertOccurrences(original, changed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing-token", "wrong-spelling", "wrong-coordinate", "wrong-source", "early-eof", "crlf-interior"})
    void lexicalOracleRejectsInvalidStream(String mutation) {
        String source = mutation.equals("crlf-interior") ? "A\r\nB" : "A B";
        var lexical = new Lexer().lex(PATH, source);
        var tokens = new ArrayList<>(lexical.tokens());
        var first = tokens.getFirst();
        switch (mutation) {
            case "missing-token" -> tokens.removeFirst();
            case "wrong-spelling" -> tokens.set(0, new Token(TokenType.SYMBOL, "X", first.span()));
            case "wrong-coordinate" -> tokens.set(0, new Token(TokenType.SYMBOL, "A",
                    new SourceSpan(PATH, new SourcePosition(0, 2, 1), new SourcePosition(1, 2, 2))));
            case "wrong-source" -> tokens.set(0, new Token(TokenType.SYMBOL, "A",
                    new SourceSpan(new SourcePath("other.zil"), first.span().start(), first.span().end())));
            case "early-eof" -> tokens.set(2, new Token(TokenType.EOF, "",
                    new SourceSpan(PATH, first.span().end(), first.span().end())));
            case "crlf-interior" -> tokens.set(2, new Token(TokenType.EOF, "",
                    new SourceSpan(PATH, new SourcePosition(2, 1, 3), new SourcePosition(2, 1, 3))));
        }
        var changed = new LexResult(tokens, List.of());
        assertThrows(AssertionError.class,
                () -> CorpusConservationChecks.assertLexicalCoverage(PATH, source, changed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "substituted", "substituted-eof"})
    void treeOracleRejectsModelThatDoesNotConserveOriginalTokens(String mutation) {
        var lexical = new Lexer().lex(PATH, "A B");
        var first = lexical.tokens().getFirst();
        var second = lexical.tokens().get(1);
        var eof = lexical.tokens().getLast();
        var nodes = new ArrayList<>(List.of(new AtomNode(first), new AtomNode(second)));
        if (mutation.equals("missing")) nodes.removeFirst();
        if (mutation.equals("substituted"))
            nodes.set(0, new AtomNode(new Token(first.type(), first.lexeme(), first.span())));
        var terminal = mutation.equals("substituted-eof") ? new Token(eof.type(), eof.lexeme(), eof.span()) : eof;
        var tree = new SyntaxDocument(List.copyOf(nodes), terminal);
        assertThrows(AssertionError.class, () -> CorpusConservationChecks.assertTokenIdentity(lexical, tree));
    }

    @ParameterizedTest
    @ValueSource(strings = {"marker", "designator", "operand", "omitted-hash"})
    void typedTreeOracleRejectsMissingOrSubstitutedOriginalComponents(String mutation) {
        var lexical = new Lexer().lex(PATH, "#T A");
        var marker = lexical.tokens().get(0);
        var designator = lexical.tokens().get(1);
        var operand = lexical.tokens().get(2);
        var eof = lexical.tokens().getLast();
        var tree = switch (mutation) {
            case "marker" -> new SyntaxDocument(List.of(new TypedNode(cloneToken(marker),
                    designator, new AtomNode(operand))), eof);
            case "designator" -> new SyntaxDocument(List.of(new TypedNode(marker,
                    cloneToken(designator), new AtomNode(operand))), eof);
            case "operand" -> new SyntaxDocument(List.of(new TypedNode(marker,
                    designator, new AtomNode(cloneToken(operand)))), eof);
            default -> new SyntaxDocument(List.of(new AtomNode(designator), new AtomNode(operand)), eof);
        };
        assertThrows(AssertionError.class, () -> CorpusConservationChecks.assertTokenIdentity(lexical, tree));
    }

    private static Token cloneToken(Token token) {
        return new Token(token.type(), token.lexeme(), token.span());
    }

    @Test
    void failedResultMustRetainExactOriginalLexicalObject() {
        var lexical = new Lexer().lex(PATH, "[");
        var substituted = new LexResult(lexical.tokens(), lexical.diagnostics());
        var result = new Parser().parse(substituted);
        assertTrue(result.hasErrors());
        assertThrows(AssertionError.class,
                () -> CorpusConservationChecks.check(PATH, "[", lexical, lexical.tokens(), result));
    }

    @Test
    void failureMessageDoesNotRenderTokens() {
        String sentinel = CorpusSyntheticFixtures.SENTINEL;
        var lexical = new Lexer().lex(PATH, sentinel);
        var token = lexical.tokens().getFirst();
        var clone = new Token(token.type(), token.lexeme(), token.span());
        var failure = assertThrows(AssertionError.class, () -> CorpusConservationChecks.assertOccurrences(
                List.of(token), List.of(clone)));
        assertFalse(failure.toString().contains(sentinel));
    }
}
