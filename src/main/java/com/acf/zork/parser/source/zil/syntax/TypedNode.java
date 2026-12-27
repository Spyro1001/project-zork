package com.acf.zork.parser.source.zil.syntax;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.Token;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import java.util.Objects;

/** Ordinary hash-typed syntax: marker, symbol designator and one complete operand.
 * No type resolution, conversion or evaluation is performed. */
public record TypedNode(Token marker, Token designator, SyntaxNode operand) implements SyntaxNode {
    public TypedNode {
        Objects.requireNonNull(marker, "marker");
        Objects.requireNonNull(designator, "designator");
        Objects.requireNonNull(operand, "operand");
        SyntaxInvariants.requireType(marker, TokenType.HASH);
        SyntaxInvariants.requireType(designator, TokenType.SYMBOL);
        SyntaxInvariants.requireBefore(marker.span(), designator.span());
        Token leading = SyntaxInvariants.leadingToken(operand);
        SyntaxInvariants.requireBefore(designator.span(), leading.span());
        if (leading.type() == TokenType.SEMICOLON) {
            throw new IllegalArgumentException("Typed operand cannot begin with a suppression marker");
        }
    }

    @Override
    public SourceSpan span() {
        return SyntaxInvariants.covering(marker.span(), SyntaxInvariants.terminalSpan(operand));
    }
}
