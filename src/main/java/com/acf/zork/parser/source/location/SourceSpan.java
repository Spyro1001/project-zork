package com.acf.zork.parser.source.location;

import java.util.Objects;

/** Half-open interval [start, end) in the original decoded source. */
public record SourceSpan(SourcePath sourcePath, SourcePosition start, SourcePosition end) {
    public SourceSpan {
        Objects.requireNonNull(sourcePath);
        Objects.requireNonNull(start);
        Objects.requireNonNull(end);
        int distance = end.offset() - start.offset();
        int lines = end.line() - start.line();
        if (distance < 0 || lines < 0
                || (lines == 0 && distance != end.column() - start.column())
                || (lines > 0 && distance < (long) lines + end.column() - 1)) {
            throw new IllegalArgumentException("Inconsistent source interval");
        }
    }

    public int length() {
        return end.offset() - start.offset();
    }
}
