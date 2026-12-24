package com.acf.zork.parser.source;

import java.util.Objects;
import java.util.regex.Pattern;

/** A canonical full Git object ID; does not attest that the object exists or is a commit. */
public record GitRevision(String value) {
    private static final Pattern FULL_HASH = Pattern.compile("(?:[0-9a-f]{40}|[0-9a-f]{64})");

    public GitRevision {
        Objects.requireNonNull(value, "value");
        if (!FULL_HASH.matcher(value).matches() || value.chars().allMatch(c -> c == '0')) {
            throw new IllegalArgumentException("Expected a nonzero full lowercase Git object ID");
        }
    }
}
