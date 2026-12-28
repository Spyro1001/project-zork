package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.SyntaxNode;
import java.util.Objects;

/** Reader evaluation or another unsupported representation retained for review. */
public record ReviewRequiredExpression(SourceProvenance provenance, SyntaxNode sourceNode, String reason)
        implements SemanticExpression {
    public ReviewRequiredExpression {
        ModelInvariants.requireNode(provenance, sourceNode);
        Objects.requireNonNull(reason, "reason");
        if (reason.isBlank()) throw new IllegalArgumentException("Review reason must not be blank");
    }
    @Override public ExpressionKind kind() { return ExpressionKind.REQUIRES_REVIEW; }
}
