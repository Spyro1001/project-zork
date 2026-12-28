package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.AtomNode;

/** Retains the token and exact lexeme; no decoding or machine-width conversion. */
public record LiteralExpression(SourceProvenance provenance, AtomNode sourceNode)
        implements SemanticExpression {
    public LiteralExpression {
        ModelInvariants.requireNode(provenance, sourceNode);
        literalKind(sourceNode);
    }

    private static ExpressionKind literalKind(AtomNode node) {
        return switch (node.token().type()) {
            case STRING -> ExpressionKind.STRING_LITERAL;
            case INTEGER -> ExpressionKind.INTEGER_LITERAL;
            case CHARACTER -> ExpressionKind.CHARACTER_LITERAL;
            default -> throw new IllegalArgumentException("Expected a literal atom");
        };
    }

    @Override public ExpressionKind kind() { return literalKind(sourceNode); }
}
