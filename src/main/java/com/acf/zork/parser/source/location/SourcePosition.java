package com.acf.zork.parser.source.location;

/** Zero-based UTF-16 offset and one-based line and UTF-16 column. */
public record SourcePosition(int offset, int line, int column) {
    public SourcePosition {
        if (offset < 0 || line < 1 || column < 1) {
            throw new IllegalArgumentException("Invalid source coordinates");
        }
    }
}
