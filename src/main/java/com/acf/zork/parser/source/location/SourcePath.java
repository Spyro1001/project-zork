package com.acf.zork.parser.source.location;

/** Canonical repository-relative path, independent of the host filesystem. */
public record SourcePath(String value) {
    public SourcePath {
        if (value.contains("\\") || value.contains(":") || value.indexOf(0) >= 0) {
            throw new IllegalArgumentException("Expected a portable relative entry path");
        }
        for (String part : value.split("/", -1)) {
            if (part.isBlank() || part.equals(".") || part.equals("..")) {
                throw new IllegalArgumentException("Invalid entry path component");
            }
        }
    }
}
