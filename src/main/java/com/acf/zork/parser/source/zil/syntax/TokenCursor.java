package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.LexResult;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;
import java.util.Objects;

/** Forward-only navigation of one structurally valid lexical stream. */
final class TokenCursor {
    private final List<Token> tokens;
    private final int eofIndex;
    private final SourceSpan extent;
    private int position;

    TokenCursor(LexResult input) {
        extent = TokenStreamInvariants.requireValid(input);
        tokens = input.tokens();
        eofIndex = tokens.size() - 1;
    }

    Token peek() {
        return tokens.get(position);
    }

    /** Nonnegative lookahead saturates at EOF, even for Integer.MAX_VALUE. */
    Token peek(int offset) {
        if (offset < 0) {
            throw new IllegalArgumentException("Lookahead must be nonnegative");
        }
        return tokens.get(offset >= eofIndex - position ? eofIndex : position + offset);
    }

    /** Return the current original token and advance unless it is EOF. */
    Token advance() {
        Token current = peek();
        if (!isAtEnd()) {
            position++;
        }
        return current;
    }

    boolean check(TokenType type) {
        return peek().type() == Objects.requireNonNull(type, "type");
    }

    /** A successful match always consumes exactly one non-EOF token. */
    boolean match(TokenType type) {
        if (type == TokenType.EOF) {
            throw new IllegalArgumentException("Use isAtEnd() or check(EOF) for termination");
        }
        if (!check(type)) {
            return false;
        }
        advance();
        return true;
    }

    boolean isAtEnd() {
        return position == eofIndex;
    }

    int position() {
        return position;
    }

    SourceSpan extent() {
        return extent;
    }
}
