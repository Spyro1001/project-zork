package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.AtomNode;

import java.util.Objects;

/** One source symbol occurrence introduced by a declaration, including each
 * individual DIRECTIONS member. Eligibility is supplied by recognition. */
public record DeclaredSymbol(DeclarationId declarationId, SymbolDomain domain,
                             AtomNode sourceNode, SymbolEligibility eligibility) {
    public DeclaredSymbol {
        Objects.requireNonNull(declarationId, "declarationId");
        Objects.requireNonNull(domain, "domain");
        Objects.requireNonNull(eligibility, "eligibility");
        ModelInvariants.name(sourceNode);
        ModelInvariants.requireWithin(declarationId.provenance().span(), sourceNode.span());
    }

    public SymbolName name() {
        return ModelInvariants.name(sourceNode);
    }

    public SymbolKey key() {
        return new SymbolKey(domain, name());
    }

    public SourceProvenance provenance() {
        return SourceProvenance.of(declarationId.provenance().expressionIndex(), sourceNode);
    }
}
