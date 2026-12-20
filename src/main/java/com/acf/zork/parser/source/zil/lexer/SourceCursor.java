package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePosition;

import java.util.NoSuchElementException;
import java.util.Objects;

/** Mutable per-scan cursor. Snapshots refer to the next unread UTF-16 unit. */
final class SourceCursor {
    private final String source;
    private int offset;
    private int line = 1;
    private int column = 1;

    SourceCursor(String source) {
        this.source = Objects.requireNonNull(source);
    }

    boolean hasNext() {
        return offset < source.length();
    }

    char peek() {
        if (!hasNext()) {
            throw new NoSuchElementException("End of source");
        }
        return source.charAt(offset);
    }

    /** Consumes one UTF-16 unit, except that CRLF advances as one newline. */
    void advance() {
        char current = peek();
        offset++;
        if (current == '\r' || current == '\n') {
            if (current == '\r' && hasNext() && peek() == '\n') {
                offset++;
            }
            line++;
            column = 1;
        } else {
            column++;
        }
    }

    SourcePosition position() {
        return new SourcePosition(offset, line, column);
    }
}
