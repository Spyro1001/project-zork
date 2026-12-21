package com.acf.zork.parser.source.zil.lexer;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Lexical categories, independent of the meaning of ZIL forms. */
public enum TokenType {
    FORM_OPEN("<"), FORM_CLOSE(">"), LIST_OPEN("("), LIST_CLOSE(")"),
    SYMBOL, INTEGER, STRING, CHARACTER,
    COMMA(","), DOT("."), QUOTE("'"), EXCLAMATION("!"), HASH("#"), SEMICOLON(";"), PERCENT("%"),
    UNKNOWN, EOF("");

    private static final Map<Character, TokenType> DELIMITERS = buildFixedLookup(
            EnumSet.of(FORM_OPEN, FORM_CLOSE, LIST_OPEN, LIST_CLOSE));
    private static final Map<Character, TokenType> READER_PREFIXES = buildFixedLookup(
            EnumSet.of(COMMA, DOT, QUOTE, EXCLAMATION, HASH, SEMICOLON, PERCENT));

    private final String fixedLexeme;

    TokenType() {
        this.fixedLexeme = null;
    }

    TokenType(String fixedLexeme) {
        this.fixedLexeme = fixedLexeme;
    }

    /** Finds structural delimiters only; reader punctuation has contextual rules. */
    static Optional<TokenType> delimiterFor(char character) {
        return Optional.ofNullable(DELIMITERS.get(character));
    }

    /** Finds reader punctuation; the scanner applies context-sensitive precedence. */
    static Optional<TokenType> readerPrefixFor(char character) {
        return Optional.ofNullable(READER_PREFIXES.get(character));
    }

    private static Map<Character, TokenType> buildFixedLookup(EnumSet<TokenType> types) {
        Map<Character, TokenType> delimiters = new HashMap<>();
        for (TokenType type : types) {
            String spelling = type.fixedLexeme;
            if (spelling == null || spelling.length() != 1) {
                throw new IllegalStateException("Expected single-character spelling for " + type);
            }
            if (delimiters.putIfAbsent(spelling.charAt(0), type) != null) {
                throw new IllegalStateException("Duplicate fixed spelling: " + spelling);
            }
        }
        return Map.copyOf(delimiters);
    }

    /** Checks fixed spelling only; the lexer classifies variable lexemes. */
    boolean acceptsLexeme(String lexeme) {
        return fixedLexeme == null || fixedLexeme.equals(lexeme);
    }
}
