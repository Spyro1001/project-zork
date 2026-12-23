package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.acf.zork.parser.source.zil.syntax.ParserTestInputs.input;
import static org.junit.jupiter.api.Assertions.*;

class TokenCursorBoundaryTest {
    @ParameterizedTest
    @ValueSource(strings = {"", " \t", "\r\n  "})
    void eofOnlyStreamSaturates(String source) {
        var input = input(source);
        var eof = input.tokens().getFirst();
        var cursor = new TokenCursor(input);
        assertTrue(cursor.isAtEnd());
        assertTrue(cursor.check(TokenType.EOF));
        for (int i = 0; i < 100; i++) {
            assertSame(eof, cursor.peek());
            assertSame(eof, cursor.peek(Integer.MAX_VALUE));
            assertSame(eof, cursor.advance());
            assertEquals(0, cursor.position());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 1000, Integer.MAX_VALUE})
    void boundedLookaheadFromNonzeroPosition(int offset) {
        var input = input("A B C D");
        var cursor = new TokenCursor(input);
        cursor.advance();
        int expected = (int) Math.min(1L + offset, input.tokens().size() - 1L);
        assertSame(input.tokens().get(expected), cursor.peek(offset));
        assertEquals(1, cursor.position());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -42, Integer.MIN_VALUE})
    void rejectsNegativeLookaheadAtAnyPosition(int offset) {
        var cursor = new TokenCursor(input("A"));
        assertThrows(IllegalArgumentException.class, () -> cursor.peek(offset));
        assertEquals(0, cursor.position());
        cursor.advance();
        assertThrows(IllegalArgumentException.class, () -> cursor.peek(offset));
        assertEquals(1, cursor.position());
    }

    @Test
    void rejectsMatchingEofBeforeAndAtEnd() {
        var cursor = new TokenCursor(input("A"));
        assertThrows(IllegalArgumentException.class, () -> cursor.match(TokenType.EOF));
        assertEquals(0, cursor.position());
        cursor.advance();
        assertThrows(IllegalArgumentException.class, () -> cursor.match(TokenType.EOF));
        assertTrue(cursor.isAtEnd());
    }

    @Test
    void rejectsNullTypesWithoutMoving() {
        var cursor = new TokenCursor(input("A"));
        assertThrows(NullPointerException.class, () -> cursor.check(null));
        assertThrows(NullPointerException.class, () -> cursor.match(null));
        assertEquals(0, cursor.position());
    }

    @Test
    void rejectsNullInput() {
        assertThrows(NullPointerException.class, () -> new TokenCursor(null));
    }

    @Test
    void eofAfterNonemptyStreamContinuesToSaturate() {
        var input = input("A B");
        var cursor = new TokenCursor(input);
        cursor.advance();
        cursor.advance();
        for (int i = 0; i < 100; i++) {
            assertSame(input.tokens().getLast(), cursor.advance());
            assertEquals(2, cursor.position());
            assertTrue(cursor.isAtEnd());
        }
    }
}
