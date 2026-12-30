package com.acf.zork.parser.source.zil.review;

import java.util.Objects;

/** Expected input/scope and actual observed snapshot, even if they disagree. */
public record EligibilityContext(EvidenceSnapshot expected, EvidenceSnapshot observed) {
    public EligibilityContext {
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(observed, "observed");
    }

    public boolean fullyMatching() {
        return expected.fullyIdentified() && observed.fullyIdentified() && expected.equals(observed);
    }
}
