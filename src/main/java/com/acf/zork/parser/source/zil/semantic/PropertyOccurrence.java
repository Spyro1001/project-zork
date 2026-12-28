package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.ListNode;

import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.ArrayList;
import java.util.List;

/** Ordered annotations of one original property list, not an interpreted value. */
public record PropertyOccurrence(AtomNode nameNode, List<SemanticExpression> expressions,
                                 SourceProvenance provenance, ListNode sourceNode) {
    public PropertyOccurrence {
        ModelInvariants.requireNode(provenance, sourceNode);
        ModelInvariants.name(nameNode);
        expressions = List.copyOf(expressions);
        ModelInvariants.requireWithin(provenance.span(), nameNode.span());
        ModelInvariants.requireAfter(sourceNode.opening().span(), nameNode.span());
        var annotated = new ArrayList<SyntaxNode>();
        annotated.add(nameNode);
        var previous = nameNode.span();
        for (var expression : expressions) {
            ModelInvariants.requireWithin(provenance, expression.provenance());
            ModelInvariants.requireAfter(previous, expression.provenance().span());
            previous = expression.provenance().span();
            annotated.add(expression.sourceNode());
        }
        ModelInvariants.requireAfter(previous, sourceNode.closing().span());
        ModelInvariants.requireDirectChildren(sourceNode.children(), annotated);
    }

    public SymbolName name() {
        return ModelInvariants.name(nameNode);
    }
}
