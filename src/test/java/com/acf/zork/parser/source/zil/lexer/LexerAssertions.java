package com.acf.zork.parser.source.zil.lexer;

import com.acf.zork.parser.source.location.SourcePath;
import com.acf.zork.parser.source.location.SourcePosition;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

final class LexerAssertions {
    // Test oracle from the documented lexical contract, not LexicalRules or SourceCursor.
    private static final String WHITESPACE = " \t\n\r\f";
    private static final Pattern LINE_BREAK = Pattern.compile("\\r\\n|\\r|\\n");

    private LexerAssertions() {
    }

    record ExpectedToken(TokenType type, String lexeme) {
    }

    static ExpectedToken expect(TokenType type, String lexeme) {
        return new ExpectedToken(type, lexeme);
    }

    static void assertTokenSequence(LexResult result, ExpectedToken... expected) {
        assertEquals(List.of(expected), spelling(result));
    }

    static void assertContainsSequence(LexResult result, ExpectedToken... expected) {
        assertTrue(Collections.indexOfSubList(spelling(result), List.of(expected)) >= 0,
                () -> "Missing token sequence: " + Arrays.toString(expected));
    }

    private static List<ExpectedToken> spelling(LexResult result) {
        return result.tokens().stream()
                .map(token -> expect(token.type(), token.lexeme()))
                .toList();
    }

    /**
     * Account for every UTF-16 unit, including preserved recovery tokens.
     * Only the five documented whitespace characters may occur in gaps.
     * Independently calculate coordinates from actual physical line endings.
     */
    static void assertSourceConservation(SourcePath path, String source, LexResult result) {
        int[] lineStarts = IntStream.concat(IntStream.of(0),
                LINE_BREAK.matcher(source).results().mapToInt(match -> match.end())).toArray();
        List<Token> tokens = result.tokens();
        assertFalse(tokens.isEmpty());
        assertEquals(TokenType.EOF, tokens.getLast().type());
        assertEquals(1L, tokens.stream().filter(token -> token.type() == TokenType.EOF).count());

        int previousEnd = 0;
        for (Token token : tokens) {
            var span = token.span();
            int start = span.start().offset();
            int end = span.end().offset();
            assertEquals(path, span.sourcePath());
            assertTrue(start >= previousEnd && end >= start && end <= source.length(),
                    () -> "Out of order or out of bounds: " + span);
            for (int i = previousEnd; i < start; i++) {
                assertTrue(WHITESPACE.indexOf(source.charAt(i)) >= 0,
                        "Unaccounted source at offset " + i);
            }
            assertEquals(source.substring(start, end), token.lexeme());
            assertCoordinate(source, lineStarts, span.start());
            assertCoordinate(source, lineStarts, span.end());
            if (token.type() == TokenType.EOF) {
                assertEquals(source.length(), start);
                assertEquals(start, end);
                assertEquals("", token.lexeme());
            } else {
                assertTrue(end > start, "Non-EOF token must consume source");
            }
            previousEnd = end;
        }
        assertEquals(source.length(), previousEnd);
    }

    private static void assertCoordinate(String source, int[] lineStarts, SourcePosition position) {
        int offset = position.offset();
        if (offset > 0 && offset < source.length()) {
            char previous = source.charAt(offset - 1);
            char next = source.charAt(offset);
            assertFalse(previous == '\r' && next == '\n', "Position splits CRLF");
            assertFalse(Character.isSurrogatePair(previous, next), "Position splits Unicode code point");
        }
        int index = Arrays.binarySearch(lineStarts, offset);
        int lineIndex = index >= 0 ? index : -index - 2;
        assertEquals(new SourcePosition(offset, lineIndex + 1, offset - lineStarts[lineIndex] + 1),
                position);
    }
}
