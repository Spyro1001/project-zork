package com.acf.zork.parser.source.zil;

import java.util.Objects;

/** Independent source and importer identities for a reproducible import. */
public record ImportIdentity(ZilParseRequest source, ToolIdentity tool) {
    public ImportIdentity {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(tool, "tool");
    }
}
