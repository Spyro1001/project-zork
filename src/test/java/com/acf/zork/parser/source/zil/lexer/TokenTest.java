package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class TokenTest {
    private static final SourcePath PATH = new SourcePath("fixture.zil");
    private static final SourcePosition START = new SourcePosition(0, 1, 1);

    private static SourceSpan span(int length) {
        return new SourceSpan(PATH, START, new SourcePosition(length, 1, length + 1));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        "FORM_OPEN|<", "FORM_CLOSE|>", "LIST_OPEN|(", "LIST_CLOSE|)",
        "COMMA|,", "DOT|.", "QUOTE|'", "EXCLAMATION|!", "HASH|#", "SEMICOLON|;", "PERCENT|%"
    })
    void enforcesFixedSpelling(TokenType type, String spelling) {
        assertEquals(spelling, new Token(type, spelling, span(1)).lexeme());
        assertThrows(IllegalArgumentException.class, () -> new Token(type, "A", span(1)));
    }

    @ParameterizedTest
    @CsvSource({"SYMBOL,WEST-OF-HOUSE", "INTEGER,0042", "CHARACTER,!\\A", "UNKNOWN,?"})
    void preservesVariableLexemes(TokenType type, String raw) {
        Token token = new Token(type, raw, span(raw.length()));
        assertEquals(raw, token.lexeme());
        assertEquals(type, token.type());
        assertEquals(token, new Token(type, raw, span(raw.length())));
    }

    @Test
    void preservesQuotesEscapesCrLfAndSupplementaryCharacters() {
        String raw = "\"a\\\"\r\n😀\"";
        SourceSpan source = new SourceSpan(PATH, START, new SourcePosition(9, 2, 4));
        Token token = new Token(TokenType.STRING, raw, source);
        assertEquals(raw, token.lexeme());
        assertEquals(source, token.span());
    }

    @Test
    void eofRequiresEmptyLexemeAndZeroWidth() {
        assertDoesNotThrow(() -> { new Token(TokenType.EOF, "", span(0)); });
        assertThrows(IllegalArgumentException.class, () -> new Token(TokenType.EOF, "x", span(1)));
        assertThrows(IllegalArgumentException.class, () -> new Token(TokenType.EOF, "", span(1)));
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "EOF")
    void rejectsEmptyNonEof(TokenType type) {
        assertThrows(IllegalArgumentException.class, () -> new Token(type, "", span(0)));
    }

    @Test
    void rejectsMismatchedLength() {
        assertThrows(IllegalArgumentException.class, () -> new Token(TokenType.SYMBOL, "AB", span(1)));
    }

    @Test
    void rejectsNullComponents() {
        assertThrows(NullPointerException.class, () -> new Token(null, "x", span(1)));
        assertThrows(NullPointerException.class, () -> new Token(TokenType.SYMBOL, null, span(1)));
        assertThrows(NullPointerException.class, () -> new Token(TokenType.SYMBOL, "x", null));
    }
}
