package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.location.SourceSpan;
import com.acf.zork.parser.source.zil.lexer.TokenType;
import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.List;
import java.util.Objects;

/** Local consistency checks only; never recognize or evaluate source. */
final class ModelInvariants {
    private ModelInvariants() {}

    static void requireNode(SourceProvenance provenance, SyntaxNode node) {
        Objects.requireNonNull(provenance, "provenance");
        Objects.requireNonNull(node, "node");
        if (!provenance.span().equals(node.span())) {
            throw new IllegalArgumentException("Provenance must locate the original node");
        }
    }

    static void requireWithin(SourceSpan outer, SourceSpan inner) {
        if (!outer.sourcePath().equals(inner.sourcePath())) {
            throw new IllegalArgumentException("Source paths differ");
        }
        // SourceSpan validates offsets AND line/column consistency.
        new SourceSpan(outer.sourcePath(), outer.start(), inner.start());
        new SourceSpan(outer.sourcePath(), inner.end(), outer.end());
    }

    static void requireWithin(SourceProvenance outer, SourceProvenance inner) {
        if (outer.expressionIndex() != inner.expressionIndex()) {
            throw new IllegalArgumentException("Top-level expression indices differ");
        }
        requireWithin(outer.span(), inner.span());
    }

    static void requireAfter(SourceSpan previous, SourceSpan next) {
        if (!previous.sourcePath().equals(next.sourcePath())) {
            throw new IllegalArgumentException("Source paths differ");
        }
        new SourceSpan(previous.sourcePath(), previous.end(), next.start());
    }

    /** Check supplied annotations against direct children in a single pass;
     * no recognition, classification or recursive traversal is performed. */
    static void requireDirectChildren(List<SyntaxNode> children, List<? extends SyntaxNode> annotations) {
        int next = 0;
        for (SyntaxNode annotation : annotations) {
            while (next < children.size() && !children.get(next).equals(annotation)) next++;
            if (next == children.size()) {
                throw new IllegalArgumentException("Annotation must identify an original direct child in order");
            }
            next++;
        }
    }

    static SymbolName name(AtomNode atom) {
        Objects.requireNonNull(atom, "atom");
        if (atom.token().type() != TokenType.SYMBOL) {
            throw new IllegalArgumentException("Expected original symbol atom");
        }
        return new SymbolName(atom.token().lexeme());
    }
}
