package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.TypedNode;

/** Explicit type designation, without type resolution or conversion. */
public record TypeDesignatedExpression(SourceProvenance provenance, TypedNode sourceNode)
        implements SemanticExpression {
    public TypeDesignatedExpression { ModelInvariants.requireNode(provenance, sourceNode); }
    @Override public ExpressionKind kind() { return ExpressionKind.TYPE_DESIGNATED; }
}
