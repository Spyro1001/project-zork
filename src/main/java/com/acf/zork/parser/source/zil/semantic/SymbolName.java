package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** Exact lexical spelling, never normalized, decoded or case-folded. */
public record SymbolName(String value) {
    public SymbolName {
        Objects.requireNonNull(value, "value");
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Empty symbol name");
        }
    }
}
