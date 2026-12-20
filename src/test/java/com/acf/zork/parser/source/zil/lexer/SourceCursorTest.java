package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePosition;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SourceCursorTest {
    @Test
    void peekDoesNotConsumeAndSnapshotsDoNotMove() {
        var cursor = new SourceCursor("AB");
        var start = cursor.position();
        assertEquals('A', cursor.peek());
        assertEquals('A', cursor.peek());
        cursor.advance();
        assertEquals('B', cursor.peek());
        assertEquals(new SourcePosition(0, 1, 1), start);
        assertEquals(new SourcePosition(1, 1, 2), cursor.position());
    }

    @Test
    void countsOriginalOffsetsAcrossNewlines() {
        var cursor = new SourceCursor("\r\n\n\r");
        cursor.advance();
        assertEquals(new SourcePosition(2, 2, 1), cursor.position());
        cursor.advance();
        assertEquals(new SourcePosition(3, 3, 1), cursor.position());
        cursor.advance();
        assertEquals(new SourcePosition(4, 4, 1), cursor.position());
        assertFalse(cursor.hasNext());
    }

    @Test
    void countsTabsAndUtf16Units() {
        var cursor = new SourceCursor("\t\uD83D\uDE00");
        while (cursor.hasNext()) {
            cursor.advance();
        }
        assertEquals(new SourcePosition(3, 1, 4), cursor.position());
    }

    @Test
    void rejectsReadingPastEndWithoutMoving() {
        var cursor = new SourceCursor("");
        assertFalse(cursor.hasNext());
        assertThrows(NoSuchElementException.class, cursor::peek);
        assertThrows(NoSuchElementException.class, cursor::advance);
        assertEquals(new SourcePosition(0, 1, 1), cursor.position());
    }
}
