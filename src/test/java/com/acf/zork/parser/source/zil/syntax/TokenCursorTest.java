package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.*;
import static org.junit.jupiter.api.Assertions.*;

class TokenCursorTest {
    @ParameterizedTest
    @EnumSource(TokenType.class)
    void checkRecognizesCurrentTokenWithoutMoving(TokenType type) {
        var input = single(type);
        var cursor = new TokenCursor(input);
        assertSame(input.tokens().getFirst(), cursor.peek());
        assertTrue(cursor.check(type));
        assertEquals(0, cursor.position());
        assertEquals(type == TokenType.EOF, cursor.isAtEnd());
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "EOF")
    void successfulMatchConsumesOneOriginalToken(TokenType type) {
        var input = single(type);
        var cursor = new TokenCursor(input);
        assertTrue(cursor.match(type));
        assertEquals(1, cursor.position());
        assertSame(input.tokens().getLast(), cursor.peek());
        assertTrue(cursor.isAtEnd());
        assertFalse(cursor.match(type));
        assertEquals(1, cursor.position());
    }

    @Test
    void failedMatchDoesNotConsumeOrChangeLookahead() {
        var input = input("<A ()>");
        var cursor = new TokenCursor(input);
        assertFalse(cursor.match(TokenType.LIST_OPEN));
        assertSame(input.tokens().getFirst(), cursor.peek());
        assertSame(input.tokens().get(1), cursor.peek(1));
        assertEquals(0, cursor.position());
        assertTrue(cursor.match(TokenType.FORM_OPEN));
        assertFalse(cursor.match(TokenType.FORM_CLOSE));
        assertSame(input.tokens().get(1), cursor.peek());
        assertEquals(1, cursor.position());
    }

    @Test
    void walksEveryTokenOfMixedSourceInOrder() {
        var input = input("<BUILD (42 ,X) ;\"text\">");
        var cursor = new TokenCursor(input);
        for (int i = 0; i < input.tokens().size() - 1; i++) {
            assertFalse(cursor.isAtEnd());
            assertSame(input.tokens().get(i), cursor.peek());
            assertSame(input.tokens().get(i), cursor.advance());
            assertEquals(i + 1, cursor.position());
        }
        assertTrue(cursor.isAtEnd());
        assertSame(input.tokens().getLast(), cursor.advance());
    }

    @Test
    void acceptsLexicalRecoveryTokensWithoutReclassifyingThem() {
        var input = input("[ A");
        assertTrue(input.hasErrors());
        var cursor = new TokenCursor(input);
        assertTrue(cursor.check(TokenType.UNKNOWN));
        assertSame(input.tokens().getFirst(), cursor.advance());
        assertTrue(cursor.check(TokenType.SYMBOL));
    }

    @Test
    void cursorsOverSameInputHaveIndependentPositions() {
        var input = input("A B");
        var first = new TokenCursor(input);
        var second = new TokenCursor(input);
        first.advance();
        assertEquals(1, first.position());
        assertEquals(0, second.position());
        assertSame(input.tokens().getFirst(), second.peek());
        assertSame(first.peek(), second.peek(1));
    }
}
