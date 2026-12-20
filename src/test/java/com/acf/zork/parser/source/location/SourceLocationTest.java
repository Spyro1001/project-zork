package com.acf.zork.parser.source.location;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SourceLocationTest {
    private final SourcePath path = new SourcePath("zork1.zil");
    private final SourcePosition start = new SourcePosition(1, 1, 2);

    @Test
    void rejectsInvalidCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> new SourcePosition(-1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> new SourcePosition(0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> new SourcePosition(0, 1, 0));
    }

    @Test
    void usesHalfOpenIntervals() {
        var span = new SourceSpan(path, start, new SourcePosition(5, 1, 6));
        assertEquals(4, span.length());
        assertEquals("ROOM", "<ROOM>".substring(span.start().offset(), span.end().offset()));
        assertEquals(0, new SourceSpan(path, start, start).length());
    }

    @Test
    void rejectsReversedOrInconsistentIntervals() {
        assertThrows(IllegalArgumentException.class,
                () -> new SourceSpan(path, start, new SourcePosition(0, 1, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> new SourceSpan(path, start, new SourcePosition(2, 1, 4)));
    }
}
