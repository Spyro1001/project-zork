package com.acf.zork.parser.source.zil.semantic;

import com.acf.zork.parser.source.zil.syntax.FormNode;

import java.util.Objects;

/** Recognized declaration-shaped occurrence, including inert or rejected candidates.
 * Recognition and contextual precedence are the responsibility of Task 6c. */
public record DeclarationCandidate(DeclarationKind kind, DeclarationContext context,
                                   SourceProvenance provenance, FormNode sourceNode) {
    public DeclarationCandidate {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(context, "context");
        ModelInvariants.requireNode(provenance, sourceNode);
    }

    public DeclarationId id() {
        return new DeclarationId(provenance);
    }
}
