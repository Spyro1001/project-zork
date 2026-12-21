package com.acf.zork.parser.source.zil.lexer;

/** Stateless recognition rules for the supported historical ZIL lexical subset. */
final class LexicalRules {
    private LexicalRules() {
    }

    static boolean isWhitespace(char character) {
        return switch (character) {
            case ' ', '\t', '\n', '\r', '\f' -> true;
            default -> false;
        };
    }

    /** Unescaped atom content is restricted to the baseline ASCII graphic repertoire. */
    static boolean isAtomCharacter(char character) {
        if (character < '!' || character > '~') {
            return false;
        }
        // Dot is a prefix only at the start of a token. Exclamation is
        // contextual; the scanner recognizes embedded !- qualifiers separately.
        return character != '"'
                && character != '[' && character != ']' && character != '{' && character != '}'
                && TokenType.delimiterFor(character).isEmpty()
                && (character == '.' || TokenType.readerPrefixFor(character).isEmpty());
    }

    /** Decimal spelling only; neither sign conversion nor numeric range checking. */
    static boolean isInteger(String lexeme) {
        if (lexeme.isEmpty()) {
            return false;
        }
        int start = lexeme.charAt(0) == '-' ? 1 : 0;
        if (start == lexeme.length()) {
            return false;
        }
        for (int i = start; i < lexeme.length(); i++) {
            char character = lexeme.charAt(i);
            if (character < '0' || character > '9') {
                return false;
            }
        }
        return true;
    }
}
