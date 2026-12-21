package com.acf.zork.parser.source.zil.lexer;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LexicalRulesTest {
    @ParameterizedTest
    @ValueSource(chars = {' ', '\t', '\n', '\r', '\f'})
    void recognizesWhitespace(char character) {
        assertTrue(LexicalRules.isWhitespace(character));
    }

    @ParameterizedTest
    @ValueSource(chars = {'\0', '\u000B', '\u00A0', '\u2003', 'A'})
    void doesNotRecognizeOtherWhitespace(char character) {
        assertFalse(LexicalRules.isWhitespace(character));
    }

    @ParameterizedTest
    @ValueSource(chars = {'A', 'z', '0', '-', '+', '?', '=', '*', '.', '\\', '_', '$'})
    void recognizesAtomContent(char character) {
        assertTrue(LexicalRules.isAtomCharacter(character));
    }

    @ParameterizedTest
    @ValueSource(chars = {'<', '>', '(', ')', '[', ']', '{', '}', '"', ',',
            '\'', '#', ';', '%', '!', ' ', '\0', '\u00A0', '\uD83D'})
    void excludesAtomBoundariesAndUnsupportedCharacters(char character) {
        assertFalse(LexicalRules.isAtomCharacter(character));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "42", "-42", "00042", "-0", "999999999999999999999"})
    void recognizesDecimalIntegerSpellings(String raw) {
        assertTrue(LexicalRules.isInteger(raw));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-", "+", "+42", "42A", "1-2", "--42",
            "\\42", "42.", "1.2", "\u0661", "*10*"})
    void rejectsNonDecimalIntegerSpellings(String raw) {
        assertFalse(LexicalRules.isInteger(raw));
    }
}
