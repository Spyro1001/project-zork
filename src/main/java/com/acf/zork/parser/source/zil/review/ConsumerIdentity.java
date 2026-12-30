package com.acf.zork.parser.source.zil.review;

/** Stable contractual identity; never a timestamp, insertion index or diagnostic message. */
public record ConsumerIdentity(String value) implements Comparable<ConsumerIdentity> {
    public ConsumerIdentity { ReviewValues.identifier(value, "value"); }
    @Override public int compareTo(ConsumerIdentity other) { return value.compareTo(other.value); }
}
