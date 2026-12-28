package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.AtomNode;
import com.acf.zork.parser.source.zil.syntax.PrefixNode;

import java.util.Optional;

/** Exact domain-aware binding of one already identified occurrence, never evaluation. */
final class ReferenceBinder {
    ReferenceAnalysis bind(SymbolIndex index, SymbolDomain domain, SemanticExpression expression,
                           ExpressionKind requiredKind, boolean contextSupported) {
        var name = expression instanceof SymbolicExpression symbolic
                ? symbolic.exactName() : Optional.<SymbolName>empty();
        var reference = new SymbolReference(domain, name, expression);
        if (!contextSupported) {
            return review(reference, "Reference context requires review");
        }
        if (expression.kind() != requiredKind || name.isEmpty()) {
            return review(reference, "Reference representation requires review");
        }
        // The exactName contract admits a bare symbol or a simple value operand.
        var node = expression.sourceNode();
        if (node instanceof PrefixNode prefix) node = prefix.operand();
        if (!(node instanceof AtomNode atom) || DeclarationShape.eligibility(atom) != SymbolEligibility.ORDINARY) {
            return review(reference, "Reference identifier representation requires review");
        }
        var group = index.group(reference.key().orElseThrow());
        ReferenceResolution resolution;
        if (group.isEmpty()) {
            resolution = new UnresolvedReference();
        } else {
            var candidates = group.orElseThrow();
            resolution = candidates.occurrences().size() == 1
                    ? new ResolvedReference(candidates.occurrences().getFirst())
                    : new AmbiguousReference(candidates);
        }
        return new ReferenceAnalysis(reference, resolution);
    }

    private static ReferenceAnalysis review(SymbolReference reference, String reason) {
        return new ReferenceAnalysis(reference, new ReviewRequiredReference(reason));
    }
}
