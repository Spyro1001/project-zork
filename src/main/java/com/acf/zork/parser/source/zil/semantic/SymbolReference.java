package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;
import java.util.Optional;

/** Reference occurrence, independent of resolution. A computed or unsupported
 * representation may lack a simple name while still retaining a lookup role. */
public record SymbolReference(SymbolDomain domain, Optional<SymbolName> name,
                              SemanticExpression expression) {
    public SymbolReference {
        Objects.requireNonNull(domain, "domain");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(expression, "expression");
        if (expression instanceof SymbolicExpression symbolic && name.isPresent()
                && !name.equals(symbolic.exactName())) {
            throw new IllegalArgumentException("Reference name must preserve the exact symbol spelling");
        }
    }

    public SourceProvenance provenance() { return expression.provenance(); }

    public Optional<SymbolKey> key() {
        return name.map(value -> new SymbolKey(domain, value));
    }
}
