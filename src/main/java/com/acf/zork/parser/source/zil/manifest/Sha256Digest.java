package com.acf.zork.parser.source.zil.manifest;

import java.util.Objects;
import java.util.regex.Pattern;

/** Canonical SHA-256 text, not a claim that any particular bytes have been verified. */
public record Sha256Digest(String value) {
    private static final Pattern HEX = Pattern.compile("[0-9a-f]{64}");

    public Sha256Digest {
        Objects.requireNonNull(value, "value");
        if (!HEX.matcher(value).matches()) {
            throw new IllegalArgumentException("Expected exactly 64 lowercase hexadecimal SHA-256 characters");
        }
    }
}
