package com.acf.zork.parser.source.zil.review;

/** Stable contractual identity; never a timestamp, insertion index or diagnostic message. */
public record EvidenceId(String value) implements Comparable<EvidenceId> {
    public EvidenceId { ReviewValues.identifier(value, "value"); }
    @Override public int compareTo(EvidenceId other) { return value.compareTo(other.value); }
}
