package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.SourceRevision;
import com.acf.zork.parser.source.location.SourcePath;

import java.nio.charset.Charset;
import java.util.Objects;

/** Logical inputs only. The runner supplies its own build version separately. */
public record ZilParseRequest(SourceRevision sourceRevision, SourcePath entryPath,
                              Charset encoding, ZilBuildOptions buildOptions) {
    public ZilParseRequest {
        Objects.requireNonNull(sourceRevision, "sourceRevision");
        Objects.requireNonNull(encoding, "encoding");
        Objects.requireNonNull(buildOptions, "buildOptions");
        Objects.requireNonNull(entryPath, "entryPath");
    }
}
