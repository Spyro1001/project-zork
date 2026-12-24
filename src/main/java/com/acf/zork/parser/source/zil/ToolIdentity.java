package com.acf.zork.parser.source.zil;

import com.acf.zork.parser.source.GitRevision;

import java.util.Objects;
import java.util.regex.Pattern;

/** Versioned identity of the ZIL importer, independent of the historical source. */
public record ToolIdentity(String name, String version, GitRevision implementationRevision) {
    public static final String TOOL_NAME = "project-zork-zil-importer";
    public static final String INITIAL_VERSION = "1.0.0";
    private static final Pattern STABLE_VERSION =
            Pattern.compile("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)");

    public ToolIdentity {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(implementationRevision, "implementationRevision");
        if (!TOOL_NAME.equals(name)) {
            throw new IllegalArgumentException("Unexpected ZIL importer name");
        }
        if (!STABLE_VERSION.matcher(version).matches()) {
            throw new IllegalArgumentException("Expected a stable semantic version (major.minor.patch)");
        }
    }
}
