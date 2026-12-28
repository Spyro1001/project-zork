package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** Stable identity within one source snapshot; independent of symbol spelling. */
public record DeclarationId(SourceProvenance provenance) {
    public DeclarationId {
        Objects.requireNonNull(provenance, "provenance");
    }
}
