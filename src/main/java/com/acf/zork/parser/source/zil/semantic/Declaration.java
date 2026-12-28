package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.FormNode;
import com.acf.zork.parser.source.zil.syntax.SyntaxNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** An accepted active header. A header is not a certification of body semantics.
 * The original form retains bodies, initializers and suppressed expressions.
 * Property annotations may be populated in a subsequent immutable snapshot. */
public record Declaration(DeclarationCandidate candidate, List<DeclaredSymbol> symbols,
                          List<PropertyOccurrence> properties) {
    public Declaration {
        Objects.requireNonNull(candidate, "candidate");
        symbols = List.copyOf(symbols);
        properties = List.copyOf(properties);
        if (candidate.context() != DeclarationContext.ACTIVE_TOP_LEVEL) {
            throw new IllegalArgumentException("Only active top-level declarations are accepted");
        }
        if (symbols.isEmpty() || (candidate.kind() != DeclarationKind.DIRECTIONS && symbols.size() != 1)) {
            throw new IllegalArgumentException("Symbol occurrence count must match declaration kind");
        }
        if (!properties.isEmpty() && candidate.kind() != DeclarationKind.ROOM
                && candidate.kind() != DeclarationKind.OBJECT) {
            throw new IllegalArgumentException("Only room and object declarations have property occurrences");
        }
        var annotated = new ArrayList<SyntaxNode>();
        var previous = candidate.sourceNode().opening().span();
        for (var symbol : symbols) {
            if (!symbol.declarationId().equals(candidate.id()) || symbol.domain() != candidate.kind().domain()) {
                throw new IllegalArgumentException("Symbol owner or domain differs from declaration");
            }
            ModelInvariants.requireWithin(candidate.provenance(), symbol.provenance());
            ModelInvariants.requireAfter(previous, symbol.provenance().span());
            previous = symbol.provenance().span();
            annotated.add(symbol.sourceNode());
        }
        for (var property : properties) {
            ModelInvariants.requireWithin(candidate.provenance(), property.provenance());
            ModelInvariants.requireAfter(previous, property.provenance().span());
            previous = property.provenance().span();
            annotated.add(property.sourceNode());
        }
        ModelInvariants.requireAfter(previous, candidate.sourceNode().closing().span());
        ModelInvariants.requireDirectChildren(candidate.sourceNode().children(), annotated);
    }

    public DeclarationId id() { return candidate.id(); }
    public DeclarationKind kind() { return candidate.kind(); }
    public SourceProvenance provenance() { return candidate.provenance(); }
    public FormNode sourceNode() { return candidate.sourceNode(); }
}
