package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.Objects;

/** Original document-local top-level expression index and precise node span.
 * ResolvedSource represents each reachable document once, not expanded includes. */
public record SourceProvenance(int expressionIndex, SourceSpan span) {
    public SourceProvenance {
        if (expressionIndex < 0) {
            throw new IllegalArgumentException("Negative expression index");
        }
        Objects.requireNonNull(span, "span");
        if (span.length() == 0) {
            throw new IllegalArgumentException("An expression occurrence must have a nonempty span");
        }
    }

    public static SourceProvenance of(int expressionIndex, SyntaxNode node) {
        return new SourceProvenance(expressionIndex, Objects.requireNonNull(node, "node").span());
    }
}
