package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.SourceRevision;

import java.nio.charset.Charset;
import java.util.Objects;

/** Logical inputs only. The runner supplies its own build version separately. */
public record ZilParseRequest(SourceRevision sourceRevision, String entryPath,
                              Charset encoding, ZilBuildOptions buildOptions) {
    public ZilParseRequest {
        Objects.requireNonNull(sourceRevision, "sourceRevision");
        Objects.requireNonNull(encoding, "encoding");
        Objects.requireNonNull(buildOptions, "buildOptions");
        if (entryPath.contains("\\") || entryPath.contains(":") || entryPath.indexOf(0) >= 0) {
            throw new IllegalArgumentException("Expected a portable relative entry path");
        }
        for (String part : entryPath.split("/", -1)) {
            if (part.isBlank() || part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException("Invalid entry path component");
            }
        }
    }
}
