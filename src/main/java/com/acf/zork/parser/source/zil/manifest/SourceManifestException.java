package com.acf.zork.parser.source.zil.manifest;

/** Invalid or unrepresentable external source manifest, independent of the JSON library. */
public final class SourceManifestException extends IllegalArgumentException {
    public SourceManifestException(String message) {
        super(message);
    }

    public SourceManifestException(String message, Throwable cause) {
        super(message, cause);
    }
}
