package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.FormNode;

/** A potentially computed form, deliberately unevaluated. */
public record ComputedExpression(SourceProvenance provenance, FormNode sourceNode)
        implements SemanticExpression {
    public ComputedExpression {
        ModelInvariants.requireNode(provenance, sourceNode);
    }

    @Override public ExpressionKind kind() { return ExpressionKind.COMPUTED; }
}
