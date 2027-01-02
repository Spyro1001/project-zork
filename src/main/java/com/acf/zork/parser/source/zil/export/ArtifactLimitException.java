package com.acf.zork.parser.source.zil.export;

/** No usable partial model is returned when a model allowance is exhausted. */
public final class ArtifactLimitException extends IllegalArgumentException {
    public enum Limit { ORIGINS, MANIFEST_ENTRIES, NODES, RELATIONSHIPS, RECORDS, LINKS, STRING, TOTAL_STRINGS, WORK }
    private final Limit limit;
    public ArtifactLimitException(Limit limit) {
        super("Artifact model allowance exceeded: " + limit);
        this.limit = java.util.Objects.requireNonNull(limit);
    }
    public Limit limit() { return limit; }
}
