package com.acf.zork.parser.source.zil.completeness;

import java.util.regex.Pattern;

/** Contract identity, independent of source and importer revision. */
public record CoverageProfileIdentity(String name, String version) {
    public static final String PROFILE_NAME = "zil-restricted-static-coverage";
    private static final Pattern VERSION = Pattern.compile("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)");
    public static final CoverageProfileIdentity INITIAL = new CoverageProfileIdentity(PROFILE_NAME, "1.0.0");

    public CoverageProfileIdentity {
        CoverageValues.nonblank(name, "name");
        CoverageValues.nonblank(version, "version");
        if (!PROFILE_NAME.equals(name) || !VERSION.matcher(version).matches()) {
            throw new IllegalArgumentException("Expected restricted profile name and stable semantic version");
        }
    }
}
