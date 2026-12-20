package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourceSpan;
import java.util.Objects;

/** An immutable token preserving the original spelling and UTF-16 span. */
public record Token(TokenType type, String lexeme, SourceSpan span) {
    public Token {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(lexeme, "lexeme");
        Objects.requireNonNull(span, "span");

        if (lexeme.length() != span.length()) {
            throw new IllegalArgumentException("Lexeme length must match source span length");
        }
        if (type != TokenType.EOF && lexeme.isEmpty()) {
            throw new IllegalArgumentException("Only EOF may have an empty lexeme");
        }
        if (!type.acceptsLexeme(lexeme)) {
            throw new IllegalArgumentException("Invalid fixed spelling for " + type);
        }
    }
}
