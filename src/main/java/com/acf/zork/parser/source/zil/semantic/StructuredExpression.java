package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.ListNode;

/** A list, with its original children retained by the syntax tree. */
public record StructuredExpression(SourceProvenance provenance, ListNode sourceNode)
        implements SemanticExpression {
    public StructuredExpression { ModelInvariants.requireNode(provenance, sourceNode); }
    @Override public ExpressionKind kind() { return ExpressionKind.STRUCTURED; }
}
