package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static com.acf.zork.parser.source.zil.syntax.SyntaxTestTokens.*;
import static org.junit.jupiter.api.Assertions.*;

class ParserDocumentTest {
    private final Parser parser = new Parser();

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t", "\r\n", " \t\r\n\f "})
    void recognizesEmptyDocument(String source) {
        var lexical = input(source);
        var result = parser.parse(lexical);
        var document = result.document().orElseThrow();
        assertSame(lexical, result.lexResult());
        assertTrue(document.expressions().isEmpty());
        assertSame(lexical.tokens().getLast(), document.eof());
        assertEquals(0, document.span().start().offset());
        assertEquals(source.length(), document.span().end().offset());
        assertTrue(result.diagnostics().isEmpty());
        assertFalse(result.hasErrors());
    }

    @Test
    void recognizesMixedTopLevelExpressionsInOrder() {
        var lexical = input("A 42 \"text\" !\\Z <F> (L) <> ()");
        var document = parser.parse(lexical).document().orElseThrow();
        var expressions = document.expressions();
        assertEquals(8, expressions.size());
        for (int i = 0; i < 4; i++) {
            assertSame(lexical.tokens().get(i), ((AtomNode) expressions.get(i)).token());
        }
        assertTrue(expressions.get(4) instanceof FormNode);
        assertTrue(expressions.get(5) instanceof ListNode);
        assertTrue(expressions.get(6) instanceof FormNode);
        assertTrue(expressions.get(7) instanceof ListNode);
        assertSame(lexical.tokens().getLast(), document.eof());
    }

    @ParameterizedTest
    @ValueSource(strings = {"<><>", "()()", "<>()", "()<>"})
    void recognizesAdjacentTopLevelCompounds(String source) {
        var lexical = input(source);
        var expressions = parser.parse(lexical).document().orElseThrow().expressions();
        assertEquals(2, expressions.size());
        for (int i = 0; i < 2; i++) {
            var node = (CompoundNode) expressions.get(i);
            assertSame(lexical.tokens().get(i * 2), node.opening());
            assertSame(lexical.tokens().get(i * 2 + 1), node.closing());
            assertTrue(node.children().isEmpty());
        }
    }

    @Test
    void rejectsNullInput() {
        assertThrows(NullPointerException.class, () -> parser.parse(null));
    }

    @Test
    void rejectsCrossSourceStream() {
        var lexical = stream(token(OTHER, TokenType.SYMBOL, "A", 0), token(TokenType.EOF, 1));
        assertThrows(IllegalArgumentException.class, () -> parser.parse(lexical));
    }

    @Test
    void rejectsOverlappingTokens() {
        var lexical = stream(token(TokenType.SYMBOL, "AB", 0), token(TokenType.SYMBOL, "C", 1),
                token(TokenType.EOF, 2));
        assertThrows(IllegalArgumentException.class, () -> parser.parse(lexical));
    }

    @Test
    void rejectsReversedTokens() {
        var lexical = stream(token(TokenType.SYMBOL, "A", 1), token(TokenType.SYMBOL, "B", 0),
                token(TokenType.EOF, 2));
        assertThrows(IllegalArgumentException.class, () -> parser.parse(lexical));
    }

    @Test
    void rejectsDiagnosticOutsideExtent() {
        var lexical = new LexResult(
                List.of(token(TokenType.EOF, 0)), List.of(lexical("outside", 0, 1)));
        assertThrows(IllegalArgumentException.class, () -> parser.parse(lexical));
    }

    @Test
    void acceptsStructurallyValidStreamWithGapsWithoutRelexing() {
        var lexical = stream(token(TokenType.SYMBOL, "A", 3), token(TokenType.EOF, 8));
        var result = parser.parse(lexical);
        var document = result.document().orElseThrow();
        assertEquals(span(0, 8), document.span());
        assertSame(lexical.tokens().getFirst(), ((AtomNode) document.expressions().getFirst()).token());
    }
}
