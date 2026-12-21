package com.acf.zork.parser.source.zil.lexer;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class TokenTypeTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        "<|FORM_OPEN", ">|FORM_CLOSE", "(|LIST_OPEN", ")|LIST_CLOSE"
    })
    void resolvesStructuralDelimiters(char spelling, TokenType type) {
        assertEquals(Optional.of(type), TokenType.delimiterFor(spelling));
        assertTrue(type.acceptsLexeme(String.valueOf(spelling)));
    }

    @ParameterizedTest
    @ValueSource(chars = {',', '.', '\'', '!', '#', ';', '%', '"', 'A', ' ', '\0'})
    void excludesReaderPunctuationAndNonDelimiters(char character) {
        assertTrue(TokenType.delimiterFor(character).isEmpty());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', value = {
        ",|COMMA", ".|DOT", "'|QUOTE", "!|EXCLAMATION", "#|HASH", ";|SEMICOLON", "%|PERCENT"
    })
    void resolvesReaderPrefixes(char spelling, TokenType type) {
        assertEquals(Optional.of(type), TokenType.readerPrefixFor(spelling));
        assertTrue(type.acceptsLexeme(String.valueOf(spelling)));
    }

    @ParameterizedTest
    @ValueSource(chars = {'<', '>', '(', ')', '"', 'A', ' ', '\0'})
    void excludesNonPrefixes(char character) {
        assertTrue(TokenType.readerPrefixFor(character).isEmpty());
    }
}
