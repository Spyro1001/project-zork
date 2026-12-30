package com.acf.zork.parser.source.zil.review;

/** Stable contractual identity; never a timestamp, insertion index or diagnostic message. */
public record FindingId(String value) implements Comparable<FindingId> {
    public FindingId { ReviewValues.identifier(value, "value"); }
    @Override public int compareTo(FindingId other) { return value.compareTo(other.value); }
}
