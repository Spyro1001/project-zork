package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** Static resolution cannot safely proceed under the approved profile. */
public record ReviewRequiredReference(String reason) implements ReferenceResolution {
    public ReviewRequiredReference {
        Objects.requireNonNull(reason, "reason");
        if (reason.isBlank()) throw new IllegalArgumentException("Review reason must not be blank");
    }
}
