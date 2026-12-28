package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** A domain-aware exact name, independent of declaration occurrence identity. */
public record SymbolKey(SymbolDomain domain, SymbolName name) {
    public SymbolKey {
        Objects.requireNonNull(domain, "domain");
        Objects.requireNonNull(name, "name");
    }
}
