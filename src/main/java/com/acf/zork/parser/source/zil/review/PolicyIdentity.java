package com.acf.zork.parser.source.zil.review;

import java.util.Objects;

/** Consumer, policy and policy revision are independently significant. */
public record PolicyIdentity(ConsumerIdentity consumer, String name, String version) {
    public PolicyIdentity {
        Objects.requireNonNull(consumer, "consumer");
        ReviewValues.identifier(name, "name");
        ReviewValues.version(version);
    }
}
