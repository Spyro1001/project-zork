package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

/** An annotation of an existing immutable syntax node, never a second AST or a value. */
public sealed interface SemanticExpression
        permits LiteralExpression, SymbolicExpression, ComputedExpression,
                QuotedExpression, StructuredExpression, TypeDesignatedExpression,
                ReviewRequiredExpression {
    ExpressionKind kind();
    SourceProvenance provenance();
    SyntaxNode sourceNode();
}
