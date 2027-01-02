package com.acf.zork.parser.source.zil.export;

/** Passive metadata-only model, not a producer or a credential. */
public sealed interface Artifact permits MetadataInventoryArtifact, DiagnosticsReportArtifact,
        StaticGraphInputArtifact {
    ArtifactHeader header();
    default ArtifactKind kind() { return header().kind(); }
}
