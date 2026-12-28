package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.Optional;

/** Represents exact identifier, global-value or local-value syntax, not its value. */
public record SymbolicExpression(SourceProvenance provenance, SyntaxNode sourceNode)
        implements SemanticExpression {
    public SymbolicExpression {
        ModelInvariants.requireNode(provenance, sourceNode);
        symbolicKind(sourceNode);
    }

    private static ExpressionKind symbolicKind(SyntaxNode node) {
        if (node instanceof AtomNode atom && atom.token().type() == TokenType.SYMBOL) {
            return ExpressionKind.SYMBOLIC_IDENTIFIER;
        }
        if (node instanceof PrefixNode prefix) {
            if (prefix.prefix().type() == TokenType.COMMA) return ExpressionKind.GLOBAL_VALUE;
            if (prefix.prefix().type() == TokenType.DOT) return ExpressionKind.LOCAL_VALUE;
        }
        throw new IllegalArgumentException("Expected identifier or value-reference syntax");
    }

    /** Only a direct symbol or a simple value operand supplies an exact name.
     * Complex operands retain their original form but need later review. */
    public Optional<SymbolName> exactName() {
        SyntaxNode operand = sourceNode instanceof PrefixNode prefix ? prefix.operand() : sourceNode;
        return operand instanceof AtomNode atom && atom.token().type() == TokenType.SYMBOL
                ? Optional.of(ModelInvariants.name(atom)) : Optional.empty();
    }

    @Override public ExpressionKind kind() { return symbolicKind(sourceNode); }
}
