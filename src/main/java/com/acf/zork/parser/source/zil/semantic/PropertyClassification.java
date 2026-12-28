package com.acf.zork.parser.source.zil.semantic;

import java.util.Objects;

/** Role and support are independent: an unsupported representation can have a known role. */
public record PropertyClassification(PropertyRole role, PropertyDisposition disposition) {
    public static final PropertyClassification UNCLASSIFIED =
            new PropertyClassification(PropertyRole.UNCLASSIFIED, PropertyDisposition.NOT_CLASSIFIED);

    public PropertyClassification {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(disposition, "disposition");
        if ((role == PropertyRole.UNCLASSIFIED) != (disposition == PropertyDisposition.NOT_CLASSIFIED)
                || (role == PropertyRole.UNKNOWN && disposition != PropertyDisposition.REVIEW_REQUIRED)) {
            throw new IllegalArgumentException("Inconsistent property classification");
        }
    }
}
