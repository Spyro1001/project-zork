package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Lexer;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** Independently positioned synthetic tokens and actual lexer fixtures. */
final class SyntaxTestTokens {
    static final SourcePath PATH = new SourcePath("syntax.zil");
    static final SourcePath OTHER = new SourcePath("other.zil");

    private SyntaxTestTokens() {
    }

    static SourcePosition position(int offset) {
        return new SourcePosition(offset, 1, offset + 1);
    }

    static SourceSpan span(int start, int end) {
        return new SourceSpan(PATH, position(start), position(end));
    }

    static Token token(TokenType type, String raw, int start) {
        return token(PATH, type, raw, start);
    }

    static Token token(SourcePath path, TokenType type, String raw, int start) {
        return new Token(type, raw, new SourceSpan(path, position(start), position(start + raw.length())));
    }

    static Token token(TokenType type, int start) {
        String raw = switch (type) {
            case FORM_OPEN -> "<";
            case FORM_CLOSE -> ">";
            case LIST_OPEN -> "(";
            case LIST_CLOSE -> ")";
            case COMMA -> ",";
            case DOT -> ".";
            case QUOTE -> "'";
            case EXCLAMATION -> "!";
            case HASH -> "#";
            case SEMICOLON -> ";";
            case PERCENT -> "%";
            case SYMBOL -> "X";
            case INTEGER -> "42";
            case STRING -> "\"x\"";
            case CHARACTER -> "!\\A";
            case UNKNOWN -> "[";
            case EOF -> "";
        };
        return token(type, raw, start);
    }

    static AtomNode atom(String raw, int start) {
        return new AtomNode(token(TokenType.SYMBOL, raw, start));
    }

    static List<Token> lex(String source) {
        var result = new Lexer().lex(PATH, source);
        assertFalse(result.hasErrors());
        return result.tokens();
    }

    enum Kind {
        FORM(TokenType.FORM_OPEN, TokenType.FORM_CLOSE),
        LIST(TokenType.LIST_OPEN, TokenType.LIST_CLOSE);

        final TokenType openType;
        final TokenType closeType;

        Kind(TokenType openType, TokenType closeType) {
            this.openType = openType;
            this.closeType = closeType;
        }

        CompoundNode build(Token opening, List<SyntaxNode> children, Token closing) {
            return switch (this) {
                case FORM -> new FormNode(opening, children, closing);
                case LIST -> new ListNode(opening, children, closing);
            };
        }

        CompoundNode build(List<SyntaxNode> children) {
            return build(token(openType, 0), children, token(closeType, 12));
        }
    }
}
