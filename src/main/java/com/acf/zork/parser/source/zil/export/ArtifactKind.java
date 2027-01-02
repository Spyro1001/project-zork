package com.acf.zork.parser.source.zil.export;

/** Stable version-1 wire tags; neither Java class names nor enum ordinals. */
public enum ArtifactKind {
    METADATA_INVENTORY("metadata-inventory"),
    DIAGNOSTICS_REPORT("diagnostics-report"),
    STATIC_GRAPH_INPUT("static-graph-input");

    private final String tag;
    ArtifactKind(String tag) { this.tag = tag; }
    public String tag() { return tag; }
}
