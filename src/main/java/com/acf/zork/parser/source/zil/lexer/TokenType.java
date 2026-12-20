package com.acf.zork.parser.source.zil.lexer;

/** Lexical categories, independent of the meaning of ZIL forms. */
public enum TokenType {
    FORM_OPEN("<"), FORM_CLOSE(">"), LIST_OPEN("("), LIST_CLOSE(")"),
    SYMBOL, INTEGER, STRING, CHARACTER,
    COMMA(","), DOT("."), QUOTE("'"), EXCLAMATION("!"), HASH("#"), SEMICOLON(";"),
    UNKNOWN, EOF("");

    private final String fixedLexeme;

    TokenType() {
        this.fixedLexeme = null;
    }

    TokenType(String fixedLexeme) {
        this.fixedLexeme = fixedLexeme;
    }

    /** Checks fixed spelling only; the lexer classifies variable lexemes. */
    boolean acceptsLexeme(String lexeme) {
        return fixedLexeme == null || fixedLexeme.equals(lexeme);
    }
}
