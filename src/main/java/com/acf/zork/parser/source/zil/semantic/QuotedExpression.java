package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

/** Quoted source selected by later context analysis. A form's effective
 * children and reader-evaluation precedence are not analyzed here. */
public record QuotedExpression(SourceProvenance provenance, SyntaxNode sourceNode)
        implements SemanticExpression {
    public QuotedExpression {
        ModelInvariants.requireNode(provenance, sourceNode);
        if (!(sourceNode instanceof FormNode)
                && !(sourceNode instanceof PrefixNode prefix && prefix.prefix().type() == TokenType.QUOTE)) {
            throw new IllegalArgumentException("Expected quote prefix or direct quotation form");
        }
    }

    @Override public ExpressionKind kind() { return ExpressionKind.QUOTED_DATA; }
}
